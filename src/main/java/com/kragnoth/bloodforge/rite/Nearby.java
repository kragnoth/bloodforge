package com.kragnoth.bloodforge.rite;

import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntity;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public final class Nearby {
    private Nearby() {}

    /** Block entities in the cube around {@code center}, nearest first, without loading chunks. */
    public static <T> List<T> blockEntities(ServerLevel level, BlockPos center, int range, Class<T> type) {
        List<BlockEntity> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(center.getX() - range); x <= SectionPos.blockToSectionCoord(center.getX() + range); x++) {
            for (int z = SectionPos.blockToSectionCoord(center.getZ() - range); z <= SectionPos.blockToSectionCoord(center.getZ() + range); z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockEntity entity : chunk.getBlockEntities().values()) {
                    BlockPos off = entity.getBlockPos().subtract(center);
                    if (type.isInstance(entity) && Math.abs(off.getX()) <= range && Math.abs(off.getY()) <= range && Math.abs(off.getZ()) <= range) found.add(entity);
                }
            }
        }
        found.sort(Comparator.comparingDouble(entity -> entity.getBlockPos().distSqr(center)));
        return found.stream().map(type::cast).toList();
    }
}
