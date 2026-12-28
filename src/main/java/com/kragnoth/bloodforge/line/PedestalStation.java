package com.kragnoth.bloodforge.line;

import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.content.infusion.BlockEntityPedestal;
import com.leclowndu93150.thaumaturge.content.infusion.EssentiaSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

/** Pulls essentia from jars around the pedestal, a point at a time, into the item beside it. */
final class PedestalStation extends Station {
    private final BlockEntityPedestal pedestal;
    private final EssentiaSources jars;
    private final Map<Identifier, Integer> poured = new HashMap<>();
    private @Nullable StepRecipe pouring;

    private PedestalStation(Level level, BlockPos line, BlockEntityPedestal pedestal) {
        super(StepKind.PEDESTAL, level, line, pedestal.getBlockPos());
        this.pedestal = pedestal;
        this.jars = new EssentiaSources(pos).drainEffectTarget(Vec3.atCenterOf(line).add(0, 0.5, 0));
    }

    static @Nullable Station find(Level level, BlockPos line) {
        for (Direction side : Direction.Plane.HORIZONTAL) {
            if (level.getBlockEntity(line.relative(side)) instanceof BlockEntityPedestal pedestal) return new PedestalStation(level, line, pedestal);
        }
        return null;
    }

    @Override
    boolean stands() {
        return !pedestal.isRemoved();
    }

    @Override
    protected boolean canPay(ServerLevel level, StepRecipe recipe) {
        return true;
    }

    /** What's been poured stays with the pedestal when the jars run dry or the item is taken away. */
    @Override
    protected boolean advance(ServerLevel level, StepRecipe recipe) {
        if (pouring != recipe) {
            pouring = recipe;
            poured.clear();
        }
        for (var price : recipe.price().entrySet()) {
            if (poured.getOrDefault(price.getKey(), 0) >= price.getValue()) continue;
            var aspect = Aspects.resolve(level, ResourceKey.create(IAspect.REGISTRY_KEY, price.getKey()));
            if (aspect != null && jars.drain(level, aspect, 0)) poured.merge(price.getKey(), 1, Integer::sum);
            return false;
        }
        return true;
    }

    @Override
    protected void pay(ServerLevel level, StepRecipe recipe) {
        poured.clear();
        level.playSound(null, line, SoundEvents.ENCHANTMENT_TABLE_USE, SoundSource.BLOCKS, 0.6f, 1.2f);
    }
}
