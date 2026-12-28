package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.cultivar.api.plant.Plant;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealArea;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.BiConsumer;
import java.util.function.Predicate;
import java.util.function.Supplier;

/** Posts small jobs around a seal's area. A golem fetches something for one purpose and hands it in where that purpose is served. */
abstract class ErrandBehavior implements ISealBehavior {
    private static final int PLAN_PERIOD = 20;
    private static final int SURVEY_PERIOD = 100;
    private static final int FORGOTTEN_AFTER = 3 * PLAN_PERIOD;
    /** On a golem carrying something one of these seals gave it, so it's still known after a reload. */
    private static final String CARRYING = "bloodforge_errand";
    private static final String TO_STORE = "";

    private record Errand(Task task, String key, Predicate<IGolemAPI> can, BiConsumer<ServerLevel, IGolemAPI> run) {}

    private record Load(ErrandBehavior owner, String purpose, ItemStack kind) {
        boolean matches(ItemStack stack) {
            return ItemStack.isSameItemSameComponents(stack, kind);
        }

        boolean isWanted(long now) {
            return now - owner.lastPlan <= FORGOTTEN_AFTER && owner.served.contains(purpose);
        }
    }

    private record Claim(ErrandBehavior owner, long until) {}

    /** What golems carry, shared so neighbouring seals leave each other's errands alone. */
    private static final Map<UUID, Load> LOADS = new HashMap<>();
    private static final Map<GlobalPos, Claim> CLAIMS = new HashMap<>();

    private final Feature feature;
    private final Map<Integer, Errand> open = new HashMap<>();
    private final Set<String> keys = new HashSet<>();
    private final Set<String> posted = new HashSet<>();
    private final Set<String> served = new HashSet<>();
    private int ticks;
    private long lastPlan;
    private @Nullable ISealEntity seal;
    /** Where each purpose is served, so a golem can be sent straight on once it has the goods. */
    private final Map<String, List<Runnable>> deliveries = new HashMap<>();
    protected Supplies supplies;

    ErrandBehavior(Feature feature) {
        this.feature = feature;
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> {
            LOADS.clear();
            CLAIMS.clear();
        });
        // Redstone stops a seal from ticking, but its golems still have to put down what they hold.
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (LOADS.isEmpty() || event.getServer().getTickCount() % PLAN_PERIOD != 0) return;
            for (ErrandBehavior owner : LOADS.values().stream().map(Load::owner).distinct().toList()) {
                if (owner.seal == null || owner.supplies == null) continue;
                ServerLevel level = owner.supplies.level();
                BlockPos pos = owner.seal.pos().pos();
                if (level.isLoaded(pos) && owner.seal.isStoppedByRedstone(level)) owner.run(level, owner.seal, false);
            }
        });
    }

    /** Looks over the area again: which machines, plants and containers there are. */
    protected abstract void survey(ServerLevel level, ISealEntity seal, List<BlockPos> cells);

    protected abstract void plan(ServerLevel level, ISealEntity seal);

    @Override
    public void tick(ServerLevel level, ISealEntity seal) {
        // Seals placed together shouldn't all plan on the same tick.
        if (ticks == 0) ticks = 1 + Math.floorMod(seal.pos().hashCode(), PLAN_PERIOD);
        int step = ticks++;
        if (step % PLAN_PERIOD == 0) run(level, seal, step % SURVEY_PERIOD == 0);
    }

    private void run(ServerLevel level, ISealEntity seal, boolean look) {
        this.seal = seal;
        LOADS.entrySet().removeIf(load -> {
            if (load.getValue().owner != this) return false;
            if (!(level.getEntity(load.getKey()) instanceof IGolemAPI golem) || !golem.asEntity().isAlive()) return true;
            if (!held(golem, load.getValue()::matches).isEmpty()) return false;
            golem.asEntity().getPersistentData().remove(CARRYING);
            return true;
        });
        open.values().removeIf(errand -> errand.task.isEnded() && keys.remove(errand.key));
        boolean working = feature.on() && !seal.isStoppedByRedstone(level);
        served.clear();
        posted.clear();
        deliveries.clear();
        if (working || LOADS.values().stream().anyMatch(load -> load.owner == this)) {
            if (supplies == null || look) {
                List<BlockPos> cells = cells(level, seal);
                supplies = new Supplies(level, cells, supplies);
                survey(level, seal, cells);
            }
            supplies.refresh();
            if (working) plan(level, seal);
            returnLeftovers(seal);
        }
        lastPlan = level.getGameTime();
        open.values().removeIf(errand -> !posted.contains(errand.key));
        keys.retainAll(posted);
    }

    private static List<BlockPos> cells(ServerLevel level, ISealEntity seal) {
        AABB box = SealArea.bounds(seal);
        List<BlockPos> cells = new ArrayList<>();
        for (BlockPos pos : BlockPos.betweenClosed((int) box.minX, (int) box.minY, (int) box.minZ,
                (int) box.maxX - 1, (int) box.maxY - 1, (int) box.maxZ - 1)) {
            if (level.hasChunkAt(pos) && !level.getBlockState(pos).isAir()) cells.add(pos.immutable());
        }
        return cells;
    }

    private void returnLeftovers(ISealEntity seal) {
        for (BlockPos store : supplies.stores()) {
            errand(seal, "return/" + store.asLong(), store,
                    golem -> isLeftover(golem) && !held(golem, stack -> isOurs(golem, stack) && Supplies.hasRoom(supplies.level(), store, stack)).isEmpty(),
                    (level, golem) -> {
                        ItemStack stack = golem.hands().release(held(golem, held -> isOurs(golem, held) && Supplies.hasRoom(level, store, held)));
                        give(level, golem, Supplies.put(level, store, stack));
                        if (held(golem, held -> isOurs(golem, held)).isEmpty()) unload(golem);
                    });
        }
    }

    private static boolean isLeftover(IGolemAPI golem) {
        if (isFree(golem) || !golem.asEntity().getPersistentData().contains(CARRYING)) return false;
        Load load = LOADS.get(golem.asEntity().getUUID());
        return load == null || !load.isWanted(golem.asEntity().level().getGameTime());
    }

    private void load(IGolemAPI golem, String purpose, ItemStack kind) {
        LOADS.put(golem.asEntity().getUUID(), new Load(this, purpose, kind.copy()));
        golem.asEntity().getPersistentData().putBoolean(CARRYING, true);
    }

    private static void unload(IGolemAPI golem) {
        LOADS.remove(golem.asEntity().getUUID());
        golem.asEntity().getPersistentData().remove(CARRYING);
    }

    /** After a reload only the mark is left, so anything held counts. */
    private static boolean isOurs(IGolemAPI golem, ItemStack stack) {
        Load load = LOADS.get(golem.asEntity().getUUID());
        return load == null || load.matches(stack);
    }

    private boolean isCarrying(IGolemAPI golem, String purpose) {
        Load load = LOADS.get(golem.asEntity().getUUID());
        return load != null && load.owner == this && load.purpose.equals(purpose) && !held(golem, load::matches).isEmpty();
    }

    protected boolean isCarried(String purpose) {
        return LOADS.values().stream().anyMatch(load -> load.owner == this && load.purpose.equals(purpose));
    }

    /** One of this seal's golems has it in hand. */
    protected boolean isInHand(Predicate<ItemStack> kind) {
        return LOADS.values().stream().anyMatch(load -> load.owner == this && kind.test(load.kind));
    }

    protected boolean isUnderWay(String purpose) {
        return keys.contains("fetch/" + purpose) || isCarried(purpose);
    }

    /** False while another seal looks after what's at {@code pos}. */
    protected boolean claim(ServerLevel level, BlockPos pos) {
        long now = level.getGameTime();
        CLAIMS.values().removeIf(claim -> claim.until < now);
        return CLAIMS.merge(GlobalPos.of(level.dimension(), pos), new Claim(this, now + FORGOTTEN_AFTER),
                (old, mine) -> old.owner == this ? mine : old).owner == this;
    }

    protected void errand(ISealEntity seal, String key, BlockPos pos, Predicate<IGolemAPI> can, BiConsumer<ServerLevel, IGolemAPI> run) {
        errand(seal, key, pos, seal.priority(), can, run);
    }

    private void errand(ISealEntity seal, String key, BlockPos pos, int priority, Predicate<IGolemAPI> can, BiConsumer<ServerLevel, IGolemAPI> run) {
        posted.add(key);
        if (!keys.add(key)) return;
        Task task = Task.atBlock(seal.pos(), pos);
        task.setPriority((byte) Math.min(priority, Byte.MAX_VALUE));
        GolemHelper.addGolemTask(supplies.level(), task);
        open.put(task.id(), new Errand(task, key, can, run));
    }

    /** Someone with empty hands gets {@code amount} of {@code find} for {@code purpose}, leaving {@code keep} of a species in store. */
    protected void fetch(ISealEntity seal, String purpose, Supplier<Supplies.@Nullable Find> search, int amount, int keep) {
        served.add(purpose);
        if (isCarried(purpose)) return;
        if (keys.contains("fetch/" + purpose)) {
            posted.add("fetch/" + purpose);
            return;
        }
        Supplies.Find find = search.get();
        if (find == null) return;
        errand(seal, "fetch/" + purpose, find.pos(), ErrandBehavior::isFree, (level, golem) -> {
            supplies.refresh();
            long spare = find.species() == null ? amount : supplies.count(find.species()) - keep;
            ItemStack stack = Supplies.take(level, find.pos(), find.stack(), (int) Math.min(spare, Math.min(amount, golem.hands().room(find.stack()))));
            if (stack.isEmpty()) return;
            load(golem, purpose, stack);
            give(level, golem, stack);
            deliveries.getOrDefault(purpose, List.of()).forEach(Runnable::run);
        });
    }

    /** Whoever carries something for {@code purpose} uses it here; {@code use} gets the stack and returns what's left. */
    protected void deliver(ISealEntity seal, String purpose, BlockPos pos, Delivery use) {
        served.add(purpose);
        Runnable post = () -> post(seal, purpose, pos, use);
        if (isCarried(purpose)) post.run();
        else deliveries.computeIfAbsent(purpose, key -> new ArrayList<>()).add(post);
    }

    /** Ranked above other seals' work, or a Store seal by the chest would take the goods straight back. */
    private void post(ISealEntity seal, String purpose, BlockPos pos, Delivery use) {
        errand(seal, "deliver/" + purpose + "/" + pos.asLong(), pos, seal.priority() + 1,
                golem -> isCarrying(golem, purpose),
                (level, golem) -> {
                    ItemStack stack = golem.hands().release(held(golem, held -> isOurs(golem, held)));
                    int before = stack.getCount();
                    ItemStack rest = use.use(level, stack);
                    if (rest.isEmpty()) unload(golem);
                    else if (rest.getCount() == before) load(golem, TO_STORE, rest);
                    give(level, golem, rest);
                });
    }

    interface Delivery {
        ItemStack use(ServerLevel level, ItemStack stack);
    }

    /** Hands over something that belongs in the store. */
    protected void bringBack(ServerLevel level, IGolemAPI golem, ItemStack stack) {
        if (stack.isEmpty()) return;
        load(golem, TO_STORE, stack);
        give(level, golem, stack);
    }

    protected static boolean isFree(IGolemAPI golem) {
        if (!golem.hands().contents().stream().allMatch(ItemStack::isEmpty)) return false;
        golem.asEntity().getPersistentData().remove(CARRYING);
        return true;
    }

    protected static ItemStack held(IGolemAPI golem, Predicate<ItemStack> wanted) {
        for (ItemStack stack : golem.hands().contents()) {
            if (!stack.isEmpty() && wanted.test(stack)) return stack.copy();
        }
        return ItemStack.EMPTY;
    }

    protected static void give(ServerLevel level, IGolemAPI golem, ItemStack stack) {
        ItemStack rest = stack.isEmpty() ? stack : golem.hands().hold(stack);
        if (!rest.isEmpty()) Block.popResource(level, golem.asEntity().blockPosition(), rest);
    }

    /** The species in the seal's filter: true for all when it's empty, turned around when it's a blacklist. */
    protected static Predicate<ResourceKey<Plant>> chosen(ServerLevel level, ISealEntity seal) {
        return seal.filter().<Predicate<ResourceKey<Plant>>>map(filter -> {
            Set<ResourceKey<Plant>> listed = new HashSet<>();
            for (ItemStack stack : filter.stacks()) {
                ResourceKey<Plant> species = Plants.species(stack, level);
                if (species != null) listed.add(species);
            }
            return listed.isEmpty() ? species -> true : species -> listed.contains(species) != filter.isBlacklist();
        }).orElse(species -> true);
    }

    @Override
    public boolean canPerform(ISealEntity seal, IGolemAPI golem, Task task) {
        Errand errand = open.get(task.id());
        if (errand == null) {
            task.end();
            return false;
        }
        return errand.can.test(golem);
    }

    @Override
    public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task) {
        Errand errand = close(task);
        if (errand != null && errand.can.test(golem)) {
            errand.run.accept(level, golem);
            golem.addRankXp(1);
            golem.swingArm();
        }
        task.end();
        return true;
    }

    private @Nullable Errand close(Task task) {
        Errand errand = open.remove(task.id());
        if (errand != null) keys.remove(errand.key);
        return errand;
    }

    @Override
    public void onTaskSuspended(ServerLevel level, ISealEntity seal, Task task) {
        close(task);
    }

    @Override
    public void onRemoved(ServerLevel level, ISealEntity seal) {
        LOADS.values().removeIf(load -> load.owner == this);
        CLAIMS.values().removeIf(claim -> claim.owner == this);
    }
}
