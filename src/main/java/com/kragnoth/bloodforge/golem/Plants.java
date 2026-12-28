package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.cultivar.content.bed.BedMode;
import com.kragnoth.cultivar.api.crop.PlantHolder;
import com.kragnoth.cultivar.api.genetics.Genome;
import com.kragnoth.cultivar.api.plant.Plant;
import com.kragnoth.cultivar.content.bed.PlanterBedBlockEntity;
import com.kragnoth.cultivar.content.bed.SeedQuality;
import com.kragnoth.cultivar.content.crop.TrellisBlock;
import com.kragnoth.cultivar.content.trial.TrialBedBlockEntity;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.content.golem.GolemInteractionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jspecify.annotations.Nullable;

public final class Plants {
    private Plants() {}

    public static boolean isPlant(Level level, BlockPos pos) {
        return level.getBlockState(pos).getBlock() instanceof PlantHolder;
    }

    /** Ripe, rooted here, and not already looked after by a running machine. */
    public static boolean golemMayHarvest(Level level, BlockPos pos) {
        return Feature.GOLEM_HARVEST.on() && level.getBlockState(pos).getBlock() instanceof PlantHolder holder
                && holder.crop(level, pos).filter(crop -> crop.isMature() && crop.rootPos().equals(pos)).isPresent()
                && !isMachineRun(level, holder.soilPos(level, pos));
    }

    static boolean isMachineRun(Level level, BlockPos soil) {
        return switch (level.getBlockEntity(soil)) {
            case TrialBedBlockEntity ignored -> true;
            case PlanterBedBlockEntity bed -> bed.getSpeed() != 0 || bed.plotMode() == BedMode.BREED;
            case null, default -> false;
        };
    }

    public static void pick(Level level, IGolemAPI golem, BlockPos pos) {
        GolemInteractionHelper.golemClick(level, golem, pos, Direction.UP, ItemStack.EMPTY, false, false);
    }

    static @Nullable Genome genome(ItemStack stack, Level level) {
        return stack.isEmpty() ? null : TrellisBlock.genomeFor(stack, level).orElse(null);
    }

    static @Nullable ResourceKey<Plant> species(ItemStack stack, Level level) {
        Genome genome = genome(stack, level);
        return genome == null ? null : genome.species().unwrapKey().orElse(null);
    }

    static double score(ItemStack stack, Level level) {
        Genome genome = genome(stack, level);
        return genome == null ? 0 : SeedQuality.score(genome);
    }
}
