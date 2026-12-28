package com.kragnoth.bloodforge.line;

import com.breakinblocks.neovitae.client.particle.ColoredParticleOptions;
import com.breakinblocks.neovitae.common.blockentity.AlchemyArrayBlockEntity;
import com.breakinblocks.neovitae.common.blockentity.HellfireForgeBlockEntity;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.common.particle.NVParticles;
import com.breakinblocks.neovitae.common.NVSounds;
import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

final class NeoVitaeStations {
    private static final Identifier BLOOD = Identifier.fromNamespaceAndPath("neovitae", "blood");

    private NeoVitaeStations() {}

    static @Nullable Station circle(Level level, BlockPos line) {
        return level.getBlockEntity(line.above()) instanceof AlchemyArrayBlockEntity array ? new Circle(level, line, array) : null;
    }

    static @Nullable Station gate(@Nullable BlockEntity above, Level level, BlockPos line) {
        return above instanceof HellfireForgeBlockEntity forge ? new Gate(level, line, forge) : null;
    }

    /** An array drawn over the line. Its owner's network pays, and unlike a hand-fed array it isn't used up. */
    private static final class Circle extends Station {
        private final AlchemyArrayBlockEntity array;

        Circle(Level level, BlockPos line, AlchemyArrayBlockEntity array) {
            super(StepKind.CHALK_CIRCLE, level, line, array.getBlockPos());
            this.array = array;
        }

        @Override
        boolean stands() {
            return !array.isRemoved();
        }

        @Override
        protected boolean canPay(ServerLevel level, StepRecipe recipe) {
            var owner = array.getOwnerBinding();
            return !owner.isEmpty() && AnimaHelper.getAnima(owner).getCurrentEV() >= recipe.price().getOrDefault(BLOOD, 0);
        }

        @Override
        protected void pay(ServerLevel level, StepRecipe recipe) {
            AnimaHelper.getAnima(array.getOwnerBinding()).syphon(AnimaTicket.create(recipe.price().getOrDefault(BLOOD, 0)));
            level.playSound(null, pos, NVSounds.ALCHEMY_ARRAY_CRAFT.get(), SoundSource.BLOCKS, 0.5f, 1);
            level.sendParticles(new ColoredParticleOptions(NVParticles.BLOOD_FLAME.get(), 0xAA0000), pos.getX() + 0.5, pos.getY(), pos.getZ() + 0.5, 10, 0.2, 0, 0.2, 0.05);
        }

        @Override
        protected boolean advance(ServerLevel level, StepRecipe recipe) {
            if (progress == 0) level.playSound(null, pos, NVSounds.ALCHEMY_ARRAY_ACTIVATE.get(), SoundSource.BLOCKS, 0.4f, 1);
            double angle = progress * Math.PI * 2 / 20;
            level.sendParticles(new ColoredParticleOptions(NVParticles.BLOOD_GLOW.get(), 0xAA0000),
                    pos.getX() + 0.5 + Math.cos(angle) * 0.4, pos.getY() + 0.1, pos.getZ() + 0.5 + Math.sin(angle) * 0.4, 1, 0, 0, 0, 0);
            return true;
        }
    }

    private static final class Gate extends Station {
        private final HellfireForgeBlockEntity forge;

        Gate(Level level, BlockPos line, HellfireForgeBlockEntity forge) {
            super(StepKind.HELLFIRE_GATE, level, line, forge.getBlockPos());
            this.forge = forge;
        }

        @Override
        boolean stands() {
            return !forge.isRemoved();
        }

        private static SpiritusType type(Identifier id) {
            return SpiritusType.valueOf(id.getPath().toUpperCase(java.util.Locale.ROOT));
        }

        @Override
        protected boolean canPay(ServerLevel level, StepRecipe recipe) {
            ItemStack gem = forge.inv.getStackInSlot(HellfireForgeBlockEntity.GEM_SLOT);
            return !gem.isEmpty() && recipe.price().entrySet().stream().allMatch(price -> SpiritusHelper.getSpiritus(gem, type(price.getKey())) >= price.getValue());
        }

        @Override
        protected void pay(ServerLevel level, StepRecipe recipe) {
            ItemStack gem = forge.inv.getStackInSlot(HellfireForgeBlockEntity.GEM_SLOT);
            recipe.price().forEach((id, amount) -> SpiritusHelper.drainSpiritus(gem, type(id), amount, true));
            boolean spent = gem.is(NVItems.RAW_SPIRITUS) && SpiritusHelper.getSpiritus(gem, SpiritusType.RAW) <= 0;
            forge.inv.setStackInSlot(HellfireForgeBlockEntity.GEM_SLOT, spent ? ItemStack.EMPTY : gem);
            level.playSound(null, pos, NVSounds.HELLFIRE_FORGE_COMPLETE.get(), SoundSource.BLOCKS, 0.6f, 1);
            level.sendParticles(new ColoredParticleOptions(NVParticles.BLOOD_GLOW.get(), 0xFF4400), line.getX() + 0.5, line.getY() + 1, line.getZ() + 0.5, 8, 0.2, 0.1, 0.2, 0);
        }

        @Override
        protected boolean advance(ServerLevel level, StepRecipe recipe) {
            if (progress == 0) level.playSound(null, pos, NVSounds.HELLFIRE_FORGE_CRAFT.get(), SoundSource.BLOCKS, 0.5f, 1);
            double reach = Math.min(1, progress * 2.0 / WORK_TICKS);
            level.sendParticles(new ColoredParticleOptions(NVParticles.BLOOD_FLAME.get(), 0xFF4400),
                    pos.getX() + 0.5, pos.getY() - reach * level.getRandom().nextDouble(), pos.getZ() + 0.5, 2, 0.05, 0, 0.05, 0.01);
            return true;
        }
    }
}
