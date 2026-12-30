package com.kragnoth.bloodforge.line;

import com.stal111.forbidden_arcanus.common.block.HephaestusForgeBlock;
import com.stal111.forbidden_arcanus.common.block.entity.forge.HephaestusForgeBlockEntity;
import com.stal111.forbidden_arcanus.common.block.entity.forge.essence.EssenceType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.Locale;

/** A Hephaestus Forge over the line pays with its own essences. The floor under it only matters for its own rituals. */
final class ForgeStation extends Station {
    private final HephaestusForgeBlockEntity forge;

    ForgeStation(Level level, BlockPos line, BlockEntity forge) {
        super(StepKind.HEPHAESTUS_FORGE, level, line, forge);
        this.forge = (HephaestusForgeBlockEntity) forge;
    }

    static @Nullable BlockEntity find(@Nullable BlockEntity above) {
        return above instanceof HephaestusForgeBlockEntity ? above : null;
    }

    private static EssenceType type(ResourceLocation id) {
        return EssenceType.valueOf(id.getPath().toUpperCase(Locale.ROOT));
    }

    private int tier() {
        return forge.getBlockState().getBlock() instanceof HephaestusForgeBlock block ? block.getLevel().ordinal() + 1 : 0;
    }

    @Override
    protected boolean canPay(ServerLevel level, StepRecipe recipe) {
        return !forge.getRitualManager().isRitualActive() && tier() >= recipe.tier()
                && recipe.price().entrySet().stream().allMatch(price -> forge.getEssenceManager().getEssence(type(price.getKey())) >= price.getValue());
    }

    @Override
    protected void pay(ServerLevel level, StepRecipe recipe) {
        recipe.price().forEach((id, amount) -> forge.getEssenceManager().increaseEssence(type(id), -amount));
        level.playSound(null, pos, SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.7f, 0.8f);
        level.sendParticles(ParticleTypes.END_ROD, line.getX() + 0.5, line.getY() + 1, line.getZ() + 0.5, 10, 0.2, 0.1, 0.2, 0.03);
    }

    @Override
    protected void working(ServerLevel level) {
        if (progress % 2 == 0) level.sendParticles(ParticleTypes.ENCHANT, pos.getX() + 0.5, pos.getY() - 0.4, pos.getZ() + 0.5, 3, 0.25, 0.2, 0.25, 0.2);
    }
}
