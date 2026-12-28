package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.cultivar.api.CultivarRegistries;
import com.kragnoth.cultivar.api.condition.GrowthCondition;
import com.kragnoth.cultivar.api.plant.Mutation;
import com.kragnoth.cultivar.api.plant.Plant;
import com.kragnoth.cultivar.content.assay.AssayingEngineBlockEntity;
import com.kragnoth.cultivar.content.bed.BedMode;
import com.kragnoth.cultivar.content.bed.PlanterBedBlockEntity;
import com.kragnoth.cultivar.content.core.lookup.FertilizerLookup;
import com.kragnoth.cultivar.content.crop.CropBlockEntity;
import com.kragnoth.cultivar.content.crop.TrellisBlock;
import com.kragnoth.cultivar.content.ledger.LedgerItem;
import com.kragnoth.cultivar.content.ledger.LedgerModule;
import com.kragnoth.cultivar.content.trial.TrialBedBlockEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.neoforge.items.ItemStackHandler;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.function.Predicate;

import static com.kragnoth.bloodforge.golem.FarmSettings.ASSAY;
import static com.kragnoth.bloodforge.golem.FarmSettings.BREED;
import static com.kragnoth.bloodforge.golem.FarmSettings.TRIALS;

public final class BreederBehavior extends ErrandBehavior {
    static final MapCodec<BreederBehavior> CODEC = BlockPos.CODEC.listOf().optionalFieldOf("frames", List.of())
            .xmap(BreederBehavior::new, behavior -> List.copyOf(behavior.frames));

    private static final int BATCH = 8;
    private static final int TRIAL_SEEDS = 4;
    /** A cross stops being bred once this many of its seeds are in store. */
    private static final int ENOUGH = 4;

    /** Grafting frames without a bed, so a child born on one can be told from a plant someone put there. */
    private final Set<BlockPos> frames;
    private final Map<BlockPos, Mutation> goals = new HashMap<>();
    /** Trellises with the wrong plant, over a bed that has been emptied for them once. */
    private final Set<BlockPos> emptied = new HashSet<>();
    private List<BlockPos> assayers = List.of();
    private List<BlockPos> trials = List.of();
    private List<BlockPos> beds = List.of();

    public BreederBehavior() {
        this(List.of());
    }

    private BreederBehavior(List<BlockPos> frames) {
        super(Feature.BREEDER_SEAL);
        this.frames = new HashSet<>(frames);
    }

    @Override
    protected void survey(ServerLevel level, ISealEntity seal, List<BlockPos> cells) {
        assayers = leaders(level, cells, AssayingEngineBlockEntity.class, AssayingEngineBlockEntity::unit);
        trials = leaders(level, cells, TrialBedBlockEntity.class, TrialBedBlockEntity::plot);
        beds = leaders(level, cells, PlanterBedBlockEntity.class, PlanterBedBlockEntity::cachedNetwork);
        for (BlockPos pos : cells) {
            if (level.getBlockEntity(pos) instanceof CropBlockEntity crop && crop.isCross() && !isOnMachine(level, pos) && frames.add(pos)) seal.markChanged(level);
        }
        goals.keySet().retainAll(beds);
    }

    private static boolean isOnMachine(ServerLevel level, BlockPos pos) {
        BlockEntity below = level.getBlockEntity(pos.below());
        return below instanceof PlanterBedBlockEntity || below instanceof TrialBedBlockEntity;
    }

    /** One position for each group of touching machines. */
    private static <T extends BlockEntity> List<BlockPos> leaders(ServerLevel level, List<BlockPos> cells, Class<T> type, Function<T, List<T>> group) {
        Set<BlockPos> seen = new HashSet<>();
        List<BlockPos> leaders = new ArrayList<>();
        for (BlockPos pos : cells) {
            BlockEntity machine = level.getBlockEntity(pos);
            if (!type.isInstance(machine) || seen.contains(pos)) continue;
            leaders.add(pos);
            group.apply(type.cast(machine)).forEach(member -> seen.add(member.getBlockPos()));
        }
        return leaders;
    }

    @Override
    protected void plan(ServerLevel level, ISealEntity seal) {
        LedgerItem.Data known = knowledge(level);
        if (seal.setting(ASSAY)) assayers.forEach(pos -> assay(level, seal, pos));
        if (seal.setting(TRIALS)) {
            trials.forEach(pos -> trial(level, seal, pos));
            shareNotes(level, seal, known);
        }
        if (seal.setting(BREED)) {
            beds.forEach(pos -> breed(level, seal, pos, known));
            collectFromFrames(level, seal);
        }
    }

    // Assaying

    private void assay(ServerLevel level, ISealEntity seal, BlockPos at) {
        if (!(level.getBlockEntity(at) instanceof AssayingEngineBlockEntity engine)) return;
        int queued = 0;
        for (var member : engine.unit()) {
            queued += member.inventory.getStackInSlot(AssayingEngineBlockEntity.SEED_IN).getCount();
            if (!member.inventory.getStackInSlot(AssayingEngineBlockEntity.SEED_OUT).isEmpty()) {
                collect(seal, member.getBlockPos(), AssayingEngineBlockEntity.SEED_OUT);
            }
        }
        if (queued >= BATCH * engine.unit().size() / 2) return;
        String purpose = "assay/" + at.asLong();
        fetch(seal, purpose, () -> supplies.any(stack -> AssayingEngineBlockEntity.isAssayable(stack) && engine.unit().stream()
                .anyMatch(member -> fits(member.inventory, AssayingEngineBlockEntity.SEED_IN, stack))), BATCH, 0);
        deliver(seal, purpose, at, (world, stack) ->
                world.getBlockEntity(at) instanceof AssayingEngineBlockEntity unit ? unit.insertIntoUnit(stack) : stack);
    }

    private static boolean fits(ItemStackHandler inventory, int slot, ItemStack stack) {
        return inventory.insertItem(slot, stack.copyWithCount(1), true).isEmpty();
    }

    // Finding new crosses

    private void trial(ServerLevel level, ISealEntity seal, BlockPos at) {
        if (!(level.getBlockEntity(at) instanceof TrialBedBlockEntity bed)) return;
        ItemStack ledger = trialLedger(bed);
        if (ledger.isEmpty()) return;
        var plot = bed.plot();
        var data = LedgerItem.data(ledger);
        Map<ResourceKey<Plant>, Integer> stocked = new HashMap<>();
        for (var member : plot) {
            for (int slot = 0; slot < TrialBedBlockEntity.SEED_SLOTS; slot++) {
                ItemStack stack = member.inventory.getStackInSlot(slot);
                var species = Plants.species(stack, level);
                if (species != null) stocked.merge(species, stack.getCount(), Integer::sum);
            }
        }
        Set<ResourceKey<Plant>> wanted = new HashSet<>();
        for (Mutation cross : level.registryAccess().registryOrThrow(CultivarRegistries.MUTATION)) {
            var a = key(cross.parentA());
            var b = key(cross.parentB());
            if (knows(data, cross) || !obtainable(stocked, a) || !obtainable(stocked, b)) continue;
            int more = (wanted.contains(a) ? 0 : 1) + (wanted.contains(b) || a.equals(b) ? 0 : 1);
            if (wanted.size() + more > plot.size() * TrialBedBlockEntity.SEED_SLOTS) continue;
            wanted.add(a);
            wanted.add(b);
        }
        for (var species : wanted) {
            if (stocked.getOrDefault(species, 0) >= TRIAL_SEEDS / 2) continue;
            String purpose = "trial/" + species.location() + "/" + at.asLong();
            if (!isUnderWay(purpose)) {
                var find = supplies.worst(seed -> species.equals(seed.species()) && isReady(seed.stack()));
                if (find == null) continue;
                if (!claim(level, first(plot))) return;
                if (plot.stream().noneMatch(member -> fitsTrial(member, find.stack()))) {
                    clearTrial(level, seal, plot, wanted);
                    continue;
                }
                fetch(seal, purpose, () -> find, TRIAL_SEEDS, 1);
            } else {
                fetch(seal, purpose, () -> null, TRIAL_SEEDS, 1);
            }
            deliver(seal, purpose, at, (world, stack) -> {
                if (!(world.getBlockEntity(at) instanceof TrialBedBlockEntity target)) return stack;
                ItemStack rest = stack;
                for (var member : target.plot()) {
                    for (int slot = 0; slot < TrialBedBlockEntity.SEED_SLOTS && !rest.isEmpty(); slot++) {
                        rest = member.inventory.insertItem(slot, rest, false);
                    }
                }
                return rest;
            });
        }
    }

    private static boolean fitsTrial(TrialBedBlockEntity bed, ItemStack stack) {
        for (int slot = 0; slot < TrialBedBlockEntity.SEED_SLOTS; slot++) {
            if (fits(bed.inventory, slot, stack)) return true;
        }
        return false;
    }

    /** Makes room by taking out seeds no trial needs any more. */
    private void clearTrial(ServerLevel level, ISealEntity seal, List<TrialBedBlockEntity> plot, Set<ResourceKey<Plant>> wanted) {
        for (var member : plot) {
            for (int slot = 0; slot < TrialBedBlockEntity.SEED_SLOTS; slot++) {
                var species = Plants.species(member.inventory.getStackInSlot(slot), level);
                if (species != null && !wanted.contains(species)) collect(seal, member.getBlockPos(), slot);
            }
        }
    }

    private boolean obtainable(Map<ResourceKey<Plant>, Integer> stocked, ResourceKey<Plant> species) {
        return stocked.containsKey(species) || supplies.count(species) > 1
                && supplies.best(seed -> species.equals(seed.species()) && isReady(seed.stack())) != null;
    }

    /** With an Assayer around, seeds are read before they're used up. */
    private boolean isReady(ItemStack stack) {
        return assayers.isEmpty() || !AssayingEngineBlockEntity.isAssayable(stack);
    }

    private static ItemStack trialLedger(TrialBedBlockEntity bed) {
        for (var member : bed.plot()) {
            ItemStack stack = member.inventory.getStackInSlot(TrialBedBlockEntity.LEDGER);
            if (!stack.isEmpty()) return stack;
        }
        return ItemStack.EMPTY;
    }

    private List<ItemStack> ledgers(ServerLevel level) {
        List<ItemStack> ledgers = new ArrayList<>();
        for (BlockPos pos : trials) {
            if (level.getBlockEntity(pos) instanceof TrialBedBlockEntity bed) ledgers.add(trialLedger(bed));
        }
        for (BlockPos pos : assayers) {
            if (level.getBlockEntity(pos) instanceof AssayingEngineBlockEntity engine && engine.unitLedger() != null) ledgers.add(engine.unitLedger());
        }
        ledgers.removeIf(ItemStack::isEmpty);
        return ledgers;
    }

    private LedgerItem.Data knowledge(ServerLevel level) {
        return ledgers(level).stream().map(LedgerItem::data).reduce(LedgerItem.Data.EMPTY, LedgerItem.Data::merge);
    }

    /** A golem copies what each Ledger is missing from the others. */
    private void shareNotes(ServerLevel level, ISealEntity seal, LedgerItem.Data known) {
        if (trials.isEmpty() || ledgers(level).stream().allMatch(ledger -> LedgerItem.data(ledger).equals(known))) return;
        BlockPos desk = trials.getFirst();
        errand(seal, "notes", desk, golem -> true, (world, golem) -> {
            LedgerItem.Data all = knowledge(world);
            ledgers(world).forEach(ledger -> ledger.set(LedgerModule.LEDGER_DATA.get(), all));
            markChanged(world, trials);
            markChanged(world, assayers);
        });
    }

    private static void markChanged(ServerLevel level, List<BlockPos> machines) {
        for (BlockPos pos : machines) {
            switch (level.getBlockEntity(pos)) {
                case TrialBedBlockEntity bed -> bed.plot().forEach(member -> touch(member.inventory, TrialBedBlockEntity.LEDGER));
                case AssayingEngineBlockEntity engine -> engine.unit().forEach(member -> touch(member.inventory, AssayingEngineBlockEntity.LEDGER));
                case null, default -> {}
            }
        }
    }

    private static void touch(ItemStackHandler inventory, int slot) {
        inventory.setStackInSlot(slot, inventory.getStackInSlot(slot));
    }

    // Breeding known crosses

    private void breed(ServerLevel level, ISealEntity seal, BlockPos at, LedgerItem.Data known) {
        if (!(level.getBlockEntity(at) instanceof PlanterBedBlockEntity first) || first.plotMode() != BedMode.BREED) {
            goals.remove(at);
            return;
        }
        var plot = first.cachedNetwork();
        for (var bed : plot) {
            for (int slot = PlanterBedBlockEntity.OUT_START; slot < PlanterBedBlockEntity.SLOTS; slot++) {
                if (Plants.species(bed.inventory.getStackInSlot(slot), level) != null) collect(seal, bed.getBlockPos(), slot);
            }
        }
        Mutation goal = goals.get(at);
        if (goal == null || !worthBreeding(level, seal, plot, goal, known)) {
            goal = level.registryAccess().registryOrThrow(CultivarRegistries.MUTATION).stream()
                    .filter(cross -> worthBreeding(level, seal, plot, cross, known))
                    .max(Comparator.comparingDouble(Mutation::chance)).orElse(null);
            if (goal == null) {
                goals.remove(at);
                return;
            }
        }
        // Only a seal that can breed here keeps others off.
        if (!claim(level, first(plot))) return;
        goals.put(at, goal);
        stockUp(seal, at, plot, PlanterBedBlockEntity.TRELLIS, stack -> stack.getItem() instanceof BlockItem item && item.getBlock() instanceof TrellisBlock);
        stockUp(seal, at, plot, PlanterBedBlockEntity.FERTILIZER, stack -> FertilizerLookup.forItem(level, stack).isPresent());
        // The bed plants from its own stock too, so only the parents may stay in it.
        for (var bed : plot) {
            for (int slot = PlanterBedBlockEntity.SEEDS; slot < PlanterBedBlockEntity.SEED_SLOTS; slot++) {
                var species = Plants.species(bed.inventory.getStackInSlot(slot), level);
                if (species != null && !species.equals(key(goal.parentA())) && !species.equals(key(goal.parentB()))) collect(seal, bed.getBlockPos(), slot);
            }
        }
        for (var bed : plot) {
            BlockPos ground = bed.getBlockPos();
            if (isFrameSquare(ground)) continue;
            // Diagonals take turns, so every frame has both parents beside it.
            place(level, seal, plot, bed, (ground.getX() & 1) == 0 ? key(goal.parentA()) : key(goal.parentB()));
        }
    }

    private static BlockPos first(List<? extends BlockEntity> plot) {
        return plot.stream().map(BlockEntity::getBlockPos).min(Comparator.comparingLong(BlockPos::asLong)).orElseThrow();
    }

    private static boolean isFrameSquare(BlockPos pos) {
        return ((pos.getX() + pos.getZ()) & 1) == 1;
    }

    /** Known or asked for by the seal's filter, still short in store, both parents at hand, and possible on this plot. */
    private boolean worthBreeding(ServerLevel level, ISealEntity seal, List<PlanterBedBlockEntity> plot, Mutation cross, LedgerItem.Data known) {
        var child = key(cross.child());
        boolean asked = seal.filter().filter(filter -> !filter.isBlacklist() && filter.stacks().stream().anyMatch(is(level, child))).isPresent();
        if (supplies.count(child) >= ENOUGH || !asked && !knows(known, cross) || !Plants.chosen(level, seal).test(child)) return false;
        for (var parent : List.of(key(cross.parentA()), key(cross.parentB()))) {
            if (supplies.count(parent) == 0 && inHand(is(level, parent)) == 0 && plot.stream().noneMatch(bed -> parent.equals(growing(level, bed.getBlockPos().above())))) return false;
        }
        return plot.stream().filter(bed -> isFrameSquare(bed.getBlockPos())).anyMatch(bed ->
                level.getBlockEntity(bed.getBlockPos().above()) instanceof CropBlockEntity crop
                        && GrowthCondition.testAll(cross.conditions(), crop.plant().context(crop.soil()), 1).canGrow());
    }

    private static @Nullable ResourceKey<Plant> growing(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof CropBlockEntity crop && crop.genome() != null
                ? crop.genome().species().unwrapKey().orElse(null) : null;
    }

    private void place(ServerLevel level, ISealEntity seal, List<PlanterBedBlockEntity> plot, PlanterBedBlockEntity bed, ResourceKey<Plant> parent) {
        BlockPos at = bed.getBlockPos().above();
        if (!(level.getBlockEntity(at) instanceof CropBlockEntity crop) || crop.isSegment() || crop.isCross()) return;
        if (parent.equals(growing(level, at))) {
            emptied.remove(at);
            return;
        }
        String purpose = "breed/" + parent.location() + "/" + at.asLong();
        if (crop.hasPlant()) {
            if (supplies.count(parent) == 0) return;
            boolean stocked = false;
            for (var member : plot) {
                for (int slot = PlanterBedBlockEntity.SEEDS; slot < PlanterBedBlockEntity.SEED_SLOTS; slot++) {
                    if (member.inventory.getStackInSlot(slot).isEmpty()) continue;
                    stocked = true;
                    if (!emptied.contains(at)) collect(seal, member.getBlockPos(), slot);
                }
            }
            if (!stocked) emptied.add(at);
            // A funnel may keep filling the bed, so empty it once and then lift anyway.
            if (emptied.contains(at)) lift(seal, at, false);
            return;
        }
        fetch(seal, purpose, () -> supplies.best(find -> parent.equals(find.species())), 1, 0);
        deliver(seal, purpose, at, (world, stack) -> {
            var genome = Plants.genome(stack, world);
            boolean planted = genome != null && world.getBlockEntity(at) instanceof CropBlockEntity spot && spot.plant(genome, stack);
            return planted ? stack.copyWithCount(stack.getCount() - 1) : stack;
        });
    }

    private void collectFromFrames(ServerLevel level, ISealEntity seal) {
        boolean changed = frames.removeIf(pos -> level.isLoaded(pos) && (!(level.getBlockEntity(pos) instanceof CropBlockEntity crop)
                || !crop.isCross() && !crop.hasPlant() || isOnMachine(level, pos)));
        if (changed) seal.markChanged(level);
        for (BlockPos pos : frames) {
            if (level.isLoaded(pos) && level.getBlockEntity(pos) instanceof CropBlockEntity crop && !crop.isCross()) lift(seal, pos, true);
        }
    }

    /** Takes the plant out as a seed, and crosses the trellis again if it was a frame. */
    private void lift(ISealEntity seal, BlockPos at, boolean frame) {
        if (!canLift(supplies.level(), at)) return;
        errand(seal, "lift/" + at.asLong(), at, ErrandBehavior::isFree, (level, golem) -> {
            if (!canLift(level, at) || !(level.getBlockEntity(at) instanceof CropBlockEntity crop)) return;
            ItemStack seed = crop.seedStack();
            crop.uproot();
            if (frame) level.setBlock(at, level.getBlockState(at).setValue(TrellisBlock.CROSS, true), Block.UPDATE_ALL);
            bringBack(level, golem, seed);
        });
    }

    private boolean canLift(ServerLevel level, BlockPos at) {
        return level.getBlockEntity(at) instanceof CropBlockEntity crop && crop.hasPlant() && !crop.isCross() && supplies.hasRoom(crop.seedStack());
    }

    private void stockUp(ISealEntity seal, BlockPos at, List<PlanterBedBlockEntity> plot, int slot, Predicate<ItemStack> kind) {
        if (plot.stream().anyMatch(bed -> !bed.inventory.getStackInSlot(slot).isEmpty())) return;
        String purpose = "bed" + slot + "/" + at.asLong();
        fetch(seal, purpose, () -> supplies.any(kind), BATCH, 0);
        deliver(seal, purpose, at, (level, stack) ->
                level.getBlockEntity(at) instanceof PlanterBedBlockEntity bed ? bed.inventory.insertItem(slot, stack, false) : stack);
    }

    /** Seeds in a machine's slot go back to the store, if it has room for them. */
    private void collect(ISealEntity seal, BlockPos at, int slot) {
        ItemStackHandler now = inventory(supplies.level(), at);
        if (now == null) return;
        ItemStack kind = now.getStackInSlot(slot).copy();
        if (kind.isEmpty() || !supplies.hasRoom(kind)) return;
        errand(seal, "collect/" + at.asLong() + "/" + slot, at, ErrandBehavior::isFree, (level, golem) -> {
            ItemStackHandler inventory = inventory(level, at);
            if (inventory == null || !ItemStack.isSameItemSameComponents(inventory.getStackInSlot(slot), kind) || !supplies.hasRoom(kind)) return;
            bringBack(level, golem, inventory.extractItem(slot, golem.hands().room(kind), false));
        });
    }

    private static @Nullable ItemStackHandler inventory(ServerLevel level, BlockPos at) {
        return switch (level.getBlockEntity(at)) {
            case AssayingEngineBlockEntity engine -> engine.inventory;
            case PlanterBedBlockEntity bed -> bed.inventory;
            case TrialBedBlockEntity bed -> bed.inventory;
            case null, default -> null;
        };
    }

    private static Predicate<ItemStack> is(ServerLevel level, ResourceKey<Plant> species) {
        return stack -> species.equals(Plants.species(stack, level));
    }

    private static ResourceKey<Plant> key(net.minecraft.core.Holder<Plant> plant) {
        return plant.unwrapKey().orElseThrow();
    }

    private static boolean knows(LedgerItem.Data data, Mutation cross) {
        return data.knows(key(cross.parentA())) && data.knows(key(cross.parentB())) && data.knows(key(cross.child()));
    }
}
