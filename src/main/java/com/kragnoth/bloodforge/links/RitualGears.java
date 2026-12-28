package com.kragnoth.bloodforge.links;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.lineshaft.feature.ritualgears.GlyphRingBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;

/** Four glyph rings around a ritual, neighbours turning opposite ways and every second pair twice as fast, carry part of its cost. */
public final class RitualGears {
    private static final Direction[] AROUND = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
    private static final int NEAREST = 2;
    private static final int FURTHEST = 8;

    private RitualGears() {}

    public static boolean aligned(ServerLevel level, BlockPos stone) {
        if (!Feature.RITUAL_GEARS.on()) return false;
        for (int out = NEAREST; out <= FURTHEST; out++) {
            for (int up = -1; up <= 2; up++) {
                if (aligned(level, stone.above(up), out)) return true;
            }
        }
        return false;
    }

    private static boolean aligned(ServerLevel level, BlockPos middle, int out) {
        float[] speeds = new float[AROUND.length];
        for (int i = 0; i < AROUND.length; i++) {
            BlockPos at = middle.relative(AROUND[i], out);
            if (!level.isLoaded(at) || !(level.getBlockEntity(at) instanceof GlyphRingBlockEntity ring) || ring.getSpeed() == 0) return false;
            speeds[i] = ring.getSpeed();
        }
        if (speeds[0] != speeds[2] || speeds[1] != speeds[3] || speeds[0] * speeds[1] > 0) return false;
        float slow = Math.min(Math.abs(speeds[0]), Math.abs(speeds[1])), fast = Math.max(Math.abs(speeds[0]), Math.abs(speeds[1]));
        return Math.abs(fast - 2 * slow) < 0.01f;
    }
}
