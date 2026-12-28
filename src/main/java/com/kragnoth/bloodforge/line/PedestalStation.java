package com.kragnoth.bloodforge.line;

import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.mojang.logging.LogUtils;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashSet;
import java.util.Set;

/** Pulls essentia from jars around the pedestal into the item beside it. */
final class PedestalStation extends Station {
    private static final Set<ResourceLocation> UNKNOWN = new HashSet<>();

    private final Essentia jars;

    PedestalStation(Level level, BlockPos line, BlockEntity pedestal) {
        super(StepKind.PEDESTAL, level, line, pedestal);
        this.jars = new Essentia(pos);
    }

    static @Nullable BlockEntity find(Level level, BlockPos line) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(line.relative(side)) instanceof BlockEntityPedestal pedestal) return pedestal;
        }
        return null;
    }

    @Override
    protected boolean canWork(ServerLevel level, StepRecipe recipe) {
        for (ResourceLocation id : recipe.price().keySet()) {
            if (Essentia.aspect(level, id) != null) continue;
            if (UNKNOWN.add(id)) LogUtils.getLogger().error("A bloodforge:pedestal recipe asks for {}, which isn't an aspect", id);
            return false;
        }
        return true;
    }

    @Override
    protected boolean canPay(ServerLevel level, StepRecipe recipe) {
        return jars.has(level, recipe.price());
    }

    @Override
    protected void working(ServerLevel level) {
        if (progress % 4 == 0) level.sendParticles(ParticleTypes.ENCHANT, line.getX() + 0.5, line.getY() + 1.4, line.getZ() + 0.5, 4, 0.2, 0.2, 0.2, 0.3);
    }

    @Override
    protected void pay(ServerLevel level, StepRecipe recipe) {
        jars.take(level, recipe.price(), Vec3.atCenterOf(line).add(0, 0.5, 0));
        level.playSound(null, line, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.6f, 1.2f);
    }
}
