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
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.phys.AABB;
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

/** Posts small jobs around a seal's area. A golem fetches something for one purpose and hands it in where that purpose is served. */
abstract class ErrandBehavior implements ISealBehavior {
    private static final int PLAN_PERIOD = 20;
    private static final int SURVEY_PERIOD = 100;

    private record Errand(String key, Predicate<IGolemAPI> can, BiConsumer<ServerLevel, IGolemAPI> run) {}

    private final Feature feature;
    private final Map<Integer, Errand> open = new HashMap<>();
    private final Map<UUID, String> purposes = new HashMap<>();
    private final Set<String> served = new HashSet<>();
    private int ticks;
    protected Supplies supplies;

    ErrandBehavior(Feature feature) {
        this.feature = feature;
    }

    /** Looks over the area again: which machines, plants and containers there are. */
    protected abstract void survey(ServerLevel level, List<BlockPos> cells);

    protected abstract void plan(ServerLevel level, ISealEntity seal);

    @Override
    public void tick(ServerLevel level, ISealEntity seal) {
        if (!feature.on() || seal.isStoppedByRedstone(level)) return;
        int step = ticks++;
        if (step % PLAN_PERIOD != 0) return;
        if (step % SURVEY_PERIOD == 0) {
            List<BlockPos> cells = cells(level, seal);
            supplies = new Supplies(level, cells.stream().filter(pos -> Supplies.isStore(level, pos)).toList());
            survey(level, cells);
        }
        supplies.refresh();
        served.clear();
        plan(level, seal);
        returnLeftovers(level, seal);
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

    private void returnLeftovers(ServerLevel level, ISealEntity seal) {
        for (BlockPos store : supplies.stores()) {
            errand(seal, "return/" + store.asLong(), store,
                    golem -> !served.contains(purposes.get(golem.asEntity().getUUID()))
                            && !held(golem, stack -> isOurs(level, stack) && Supplies.hasRoom(level, store, stack)).isEmpty(),
                    (world, golem) -> {
                        ItemStack stack = golem.hands().release(held(golem, held -> isOurs(world, held)));
                        give(world, golem, Supplies.put(world, store, stack));
                        purposes.remove(golem.asEntity().getUUID());
                    });
        }
    }

    protected boolean isOurs(ServerLevel level, ItemStack stack) {
        return Plants.species(stack, level) != null;
    }

    protected void errand(ISealEntity seal, String key, BlockPos pos, Predicate<IGolemAPI> can, BiConsumer<ServerLevel, IGolemAPI> run) {
        if (open.values().stream().anyMatch(errand -> errand.key.equals(key))) return;
        Task task = Task.atBlock(seal.pos(), pos);
        task.setPriority(seal.priority());
        GolemHelper.addGolemTask(supplies.level(), task);
        open.put(task.id(), new Errand(key, can, run));
    }

    /** Someone with empty hands gets {@code amount} of {@code find} for {@code purpose}. */
    protected void fetch(ISealEntity seal, String purpose, Supplies.@Nullable Find find, int amount) {
        served.add(purpose);
        if (find == null || amount <= 0) return;
        errand(seal, "fetch/" + purpose, find.pos(), ErrandBehavior::isFree, (level, golem) -> {
            ItemStack stack = Supplies.take(level, find.pos(), find.stack(), Math.min(amount, golem.hands().room(find.stack())));
            if (!stack.isEmpty()) {
                purposes.put(golem.asEntity().getUUID(), purpose);
                give(level, golem, stack);
            }
        });
    }

    /** Whoever carries something for {@code purpose} uses it here; {@code use} gets the stack and returns what's left. */
    protected void deliver(ISealEntity seal, String purpose, BlockPos pos, Delivery use) {
        served.add(purpose);
        errand(seal, "deliver/" + purpose + "/" + pos.asLong(), pos,
                golem -> purpose.equals(purposes.get(golem.asEntity().getUUID())) && !held(golem, stack -> true).isEmpty(),
                (level, golem) -> {
                    ItemStack stack = golem.hands().release(held(golem, held -> true));
                    int before = stack.getCount();
                    ItemStack rest = use.use(level, stack);
                    if (rest.isEmpty() || rest.getCount() == before) purposes.remove(golem.asEntity().getUUID());
                    give(level, golem, rest);
                });
    }

    interface Delivery {
        ItemStack use(ServerLevel level, ItemStack stack);
    }

    /** Hands over something that belongs in the store. */
    protected void bringBack(ServerLevel level, IGolemAPI golem, ItemStack stack) {
        purposes.remove(golem.asEntity().getUUID());
        give(level, golem, stack);
    }

    protected static boolean isFree(IGolemAPI golem) {
        return golem.hands().contents().stream().allMatch(ItemStack::isEmpty);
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
        return feature.on() && errand.can.test(golem);
    }

    @Override
    public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task) {
        Errand errand = open.remove(task.id());
        if (errand != null && errand.can.test(golem)) {
            errand.run.accept(level, golem);
            golem.addRankXp(1);
            golem.swingArm();
        }
        task.end();
        return true;
    }

    @Override
    public void onTaskSuspended(ServerLevel level, ISealEntity seal, Task task) {
        open.remove(task.id());
    }
}
