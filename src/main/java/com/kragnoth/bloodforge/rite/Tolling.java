package com.kragnoth.bloodforge.rite;

import com.kragnoth.bloodforge.Deeds;
import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.blockentity.MasterRitualStoneBlockEntity;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.content.equipment.bell.AbstractBellBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;

/** A Create bell rung on a ritual's beat makes it cheaper for a while; off the beat, dearer. */
public final class Tolling {
    private static final int RANGE = 8;
    private static final int LASTS = 1200;
    private static final int SHORTEST_BEAT = 80;
    private static final int LEEWAY = 8;
    private static final double SHARE = 0.2;

    private Tolling() {}

    public interface Stone {
        /** Ticks since the last beat, or -1 when no ritual runs. */
        long bloodforge$sinceBeat();

        long bloodforge$beat();

        void bloodforge$toll(boolean onBeat, long until);
    }

    /** Rituals that act all the time still get a beat one can hear. */
    public static long beat(int refresh) {
        return refresh <= 0 ? SHORTEST_BEAT : (long) refresh * Math.ceilDiv(SHORTEST_BEAT, refresh);
    }

    public static void rung(ServerLevel level, BlockPos bell) {
        if (!Feature.TOLLING_HOUR.on()) return;
        for (MasterRitualStoneBlockEntity stone : Nearby.blockEntities(level, bell, RANGE, MasterRitualStoneBlockEntity.class)) {
            long since = ((Stone) stone).bloodforge$sinceBeat();
            if (since < 0) continue;
            boolean onBeat = Math.min(since, ((Stone) stone).bloodforge$beat() - since) <= LEEWAY;
            ((Stone) stone).bloodforge$toll(onBeat, level.getGameTime() + LASTS);
            if (onBeat) Deeds.near(level, bell, "rang_on_beat");
            BlockPos pos = stone.getBlockPos();
            level.sendParticles(onBeat ? ParticleTypes.NOTE : ParticleTypes.SMOKE, pos.getX() + 0.5, pos.getY() + 1.3, pos.getZ() + 0.5, 8, 0.4, 0.2, 0.4, 0.05);
            level.playSound(null, pos, onBeat ? SoundEvents.AMETHYST_BLOCK_RESONATE : SoundEvents.RESPAWN_ANCHOR_DEPLETE.value(), SoundSource.BLOCKS, 0.8f, onBeat ? 1.2f : 0.6f);
        }
    }

    /** A soft tick on the beat, for whoever stands at the bell. */
    public static void tick(ServerLevel level, BlockPos stone) {
        if (!Feature.TOLLING_HOUR.on() || Nearby.blockEntities(level, stone, RANGE, AbstractBellBlockEntity.class).isEmpty()) return;
        level.playSound(null, stone, SoundEvents.NOTE_BLOCK_HAT.value(), SoundSource.BLOCKS, 0.7f, 0.8f);
        level.sendParticles(ParticleTypes.NOTE, stone.getX() + 0.5, stone.getY() + 1.2, stone.getZ() + 0.5, 1, 0, 0, 0, 0);
    }

    /** Gives back a share of what the ritual just used, or takes one more if the bell was off the beat. */
    public static void settle(MasterRitualStoneBlockEntity stone, int before, boolean tolled, boolean onBeat, boolean geared) {
        var anima = AnimaHelper.getAnima(stone.getOwner());
        int used = before - anima.getCurrentEV();
        double saved = (tolled && Feature.TOLLING_HOUR.on() ? onBeat ? SHARE : -SHARE : 0) + (geared ? SHARE : 0);
        int share = (int) (used * Math.abs(saved));
        if (used <= 0 || share <= 0) return;
        if (saved > 0) anima.add(AnimaTicket.create(share), Integer.MAX_VALUE);
        else anima.syphon(AnimaTicket.create(share));
    }
}
