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
import com.kragnoth.cultivar.content.vault.SeedVaultBlockEntity;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.content.golem.GolemInteractionHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;
import java.util.function.Predicate;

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

    /** The vault's contents as golems may use them, or null where there's no Seed Vault. */
    static @Nullable ResourceHandler<ItemResource> vault(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SeedVaultBlockEntity vault ? vault.automation : null;
    }

    static int vaultVersion(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SeedVaultBlockEntity vault ? vault.storage.version() : -1;
    }

    /** The species in the seal's filter: true for all when it's empty, turned around when it's a blacklist. */
    static Predicate<ResourceKey<Plant>> chosen(ServerLevel level, ISealEntity seal) {
        return seal.filter().<Predicate<ResourceKey<Plant>>>map(filter -> {
            Set<ResourceKey<Plant>> listed = new HashSet<>();
            for (ItemStack stack : filter.stacks()) {
                ResourceKey<Plant> species = species(stack, level);
                if (species != null) listed.add(species);
            }
            return listed.isEmpty() ? species -> true : species -> listed.contains(species) != filter.isBlacklist();
        }).orElse(species -> true);
    }
}
