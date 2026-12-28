package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.cultivar.api.genetics.Genome;
import com.kragnoth.cultivar.api.plant.Plant;
import com.kragnoth.cultivar.content.core.lookup.FertilizerLookup;
import com.kragnoth.cultivar.content.crop.CropBlockEntity;
import com.kragnoth.cultivar.content.crop.CultivarSeedItem;
import com.kragnoth.cultivar.content.crop.plant.PlantCore;
import com.kragnoth.cultivar.content.field.FieldCropBlockEntity;
import com.kragnoth.cultivar.content.field.FieldPlanting;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.FarmlandBlock;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

import static com.kragnoth.bloodforge.golem.FarmSettings.FERTILIZE;
import static com.kragnoth.bloodforge.golem.FarmSettings.PLANT;
import static com.kragnoth.bloodforge.golem.FarmSettings.WEED;

public final class GardenerBehavior extends ErrandBehavior {
    private static final int CARRY = 8;
    private static final int PLANT_JOBS = 8;
    private static final int RETRY_TICKS = 1200;
    private static final int NO_SEED_TICKS = 200;
    private static final String FERTILIZER = "fertilizer";

    /** Plots nothing suits, and plants that won't take fertilizer, until when. */
    private final Map<BlockPos, Long> refused = new HashMap<>();
    private final Map<BlockPos, Long> unfed = new HashMap<>();
    /** The first plot the last plan had no time for. */
    private @Nullable BlockPos next;
    private List<BlockPos> plots = List.of();
    private int planted;
    private int searches;

    public GardenerBehavior() {
        super(Feature.GARDENER_SEAL);
    }

    @Override
    protected void survey(ServerLevel level, ISealEntity seal, List<BlockPos> cells) {
        plots = cells.stream().filter(pos -> Plants.isPlant(level, pos) || level.getBlockState(pos).getBlock() instanceof FarmlandBlock).toList();
        refused.values().removeIf(until -> until < level.getGameTime());
        unfed.values().removeIf(until -> until < level.getGameTime());
    }

    @Override
    protected void plan(ServerLevel level, ISealEntity seal) {
        Predicate<ResourceKey<Plant>> chosen = Plants.chosen(level, seal);
        boolean hungry = false;
        planted = 0;
        searches = 0;
        int start = Math.max(0, plots.indexOf(next));
        next = null;
        for (int i = 0; i < plots.size(); i++) {
            BlockPos pos = plots.get((start + i) % plots.size());
            if (level.getBlockState(pos).getBlock() instanceof FarmlandBlock) {
                if (seal.setting(PLANT) && level.getBlockState(pos.above()).isAir()) plant(level, seal, pos, pos.above(), chosen);
                continue;
            }
            var plant = plantAt(level, pos);
            if (plant == null || Plants.isMachineRun(level, pos.below())) continue;
            if (level.getBlockEntity(pos) instanceof CropBlockEntity crop) {
                if (crop.isSegment()) continue;
                if (crop.hasWeed()) {
                    if (seal.setting(WEED)) weed(seal, pos);
                    continue;
                }
                if (crop.isCross()) continue;
                if (!crop.hasPlant()) {
                    if (seal.setting(PLANT)) plant(level, seal, pos, pos, chosen);
                    continue;
                }
            }
            if (seal.setting(FERTILIZE) && canGrow(level, pos)) {
                hungry = true;
                fertilize(seal, pos);
            }
        }
        if (hungry) {
            fetch(seal, FERTILIZER, () -> supplies.any(stack -> FertilizerLookup.forItem(level, stack).isPresent()), CARRY, 0);
        }
    }

    private static @Nullable PlantCore plantAt(ServerLevel level, BlockPos pos) {
        return switch (level.getBlockEntity(pos)) {
            case CropBlockEntity crop -> crop.plant();
            case FieldCropBlockEntity crop -> crop.rootPos().equals(pos) ? crop.plant() : null;
            case null, default -> null;
        };
    }

    private boolean canGrow(ServerLevel level, BlockPos pos) {
        var plant = plantAt(level, pos);
        return plant != null && plant.hasPlant() && !plant.isMature() && unfed.getOrDefault(pos, 0L) <= level.getGameTime();
    }

    private void weed(ISealEntity seal, BlockPos at) {
        errand(seal, "weed/" + at.asLong(), at, golem -> true, (level, golem) -> {
            if (level.getBlockEntity(at) instanceof CropBlockEntity crop) crop.clearWeeds(drop -> Block.popResource(level, at, drop));
        });
    }

    private void fertilize(ISealEntity seal, BlockPos at) {
        deliver(seal, FERTILIZER, at, (level, stack) -> {
            var plant = plantAt(level, at);
            var fertilizer = FertilizerLookup.forItem(level, stack);
            if (plant == null || fertilizer.isEmpty() || !plant.fertilize(fertilizer.get(), false)) {
                unfed.put(at, level.getGameTime() + RETRY_TICKS);
                return stack;
            }
            level.levelEvent(1505, at, 0);
            return stack.copyWithCount(stack.getCount() - 1);
        });
    }

    /** The best seed that suits the soil, and never the last of its kind. */
    private void plant(ServerLevel level, ISealEntity seal, BlockPos plot, BlockPos at, Predicate<ResourceKey<Plant>> chosen) {
        String purpose = "plant/" + at.asLong();
        Supplies.Find find = null;
        if (!isUnderWay(purpose)) {
            if (refused.getOrDefault(at, 0L) > level.getGameTime()) return;
            if (planted >= PLANT_JOBS || searches >= PLANT_JOBS) {
                if (next == null) next = plot;
                return;
            }
            searches++;
            boolean trellis = level.getBlockEntity(at) instanceof CropBlockEntity;
            find = supplies.best(seed -> seed.species() != null && chosen.test(seed.species())
                    && supplies.count(seed.species()) > 1
                    && (trellis || seed.stack().getItem() instanceof CultivarSeedItem)
                    && FieldPlanting.soilAccepts(level, at, Plants.genome(seed.stack(), level)));
            if (find == null) {
                refused.put(at, level.getGameTime() + NO_SEED_TICKS);
                return;
            }
        }
        planted++;
        Supplies.Find seed = find;
        fetch(seal, purpose, () -> seed, 1, 1);
        deliver(seal, purpose, at, GardenerBehavior::sow);
    }

    private static ItemStack sow(ServerLevel level, BlockPos at, ItemStack stack) {
        Genome genome = Plants.genome(stack, level);
        boolean sown = genome != null && (level.getBlockEntity(at) instanceof CropBlockEntity crop ? crop.plant(genome, stack)
                : FieldPlanting.tryPlant(level, at.below(), stack.copy(), null) == FieldPlanting.Result.PLANTED);
        return sown ? stack.copyWithCount(stack.getCount() - 1) : stack;
    }

    private void deliver(ISealEntity seal, String purpose, BlockPos at, Sowing sowing) {
        deliver(seal, purpose, at, (Delivery) (level, stack) -> sowing.sow(level, at, stack));
    }

    private interface Sowing {
        ItemStack sow(ServerLevel level, BlockPos at, ItemStack stack);
    }
}
