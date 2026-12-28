package com.kragnoth.bloodforge.rite;

import com.kragnoth.bloodforge.Deeds;
import com.breakinblocks.neovitae.client.particle.ColoredParticleOptions;
import com.breakinblocks.neovitae.common.NVSounds;
import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.particle.NVParticles;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundSource;

/** A blood altar near an infusion matrix pays for each mishap before it happens. */
public final class SanguineInfusion {
    private static final int RANGE = 8;
    private static final int COST = 500;

    private SanguineInfusion() {}

    public static boolean soothe(ServerLevel level, BlockPos matrix) {
        if (!Feature.SANGUINE_INFUSION.on()) return false;
        for (AraVitaeTile altar : Nearby.blockEntities(level, matrix, RANGE, AraVitaeTile.class)) {
            if (altar.getMainTank() < COST) continue;
            altar.drainMainTank(COST);
            BlockPos pos = altar.getBlockPos();
            var drop = new ColoredParticleOptions(NVParticles.BLOOD_GLOW.get(), 0xAA0000);
            for (int i = 0; i <= 12; i++) {
                double t = i / 12.0;
                level.sendParticles(drop, pos.getX() + 0.5 + (matrix.getX() - pos.getX()) * t, pos.getY() + 1 + (matrix.getY() - pos.getY()) * t + Math.sin(t * Math.PI) * 0.8,
                        pos.getZ() + 0.5 + (matrix.getZ() - pos.getZ()) * t, 1, 0, 0, 0, 0);
            }
            level.playSound(null, matrix, NVSounds.ALCHEMY_ARRAY_CRAFT.get(), SoundSource.BLOCKS, 0.5f, 0.7f);
            Deeds.near(level, matrix, "soothed_infusion");
            return true;
        }
        return false;
    }
}
