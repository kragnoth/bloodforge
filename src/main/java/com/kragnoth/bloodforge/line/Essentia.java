package com.kragnoth.bloodforge.line;

import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.leclowndu93150.thaumaturge.api.aspect.IAspectSource;
import com.leclowndu93150.thaumaturge.content.infusion.EssentiaSources;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.SectionPos;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Jars around a block that pay a whole price at once, or nothing. */
public final class Essentia {
    private static final int RANGE = 12;
    private static final int RESCAN_TICKS = 40;

    private final BlockPos center;
    private List<BlockPos> jars = List.of();
    private long rescanAt;

    public Essentia(BlockPos center) {
        this.center = center.immutable();
    }

    public static @Nullable Holder<IAspect> aspect(ServerLevel level, Identifier id) {
        return Aspects.resolve(level, ResourceKey.create(IAspect.REGISTRY_KEY, id));
    }

    public boolean has(ServerLevel level, Map<Identifier, Integer> price) {
        if (level.getGameTime() >= rescanAt) {
            jars = scan(level);
            rescanAt = level.getGameTime() + RESCAN_TICKS;
        }
        for (var part : price.entrySet()) {
            var aspect = aspect(level, part.getKey());
            if (aspect == null) return false;
            int stored = 0;
            for (BlockPos pos : jars) {
                if (level.hasChunkAt(pos) && level.getCapability(AspectCapabilities.CONTAINER, pos, null) instanceof IAspectSource jar && !jar.isBlocked()) {
                    stored += jar.amountOf(aspect);
                }
            }
            if (stored < part.getValue()) return false;
        }
        return true;
    }

    public boolean take(ServerLevel level, Map<Identifier, Integer> price, Vec3 target) {
        if (!has(level, price)) return false;
        EssentiaSources sources = new EssentiaSources(center, RANGE).drainEffectTarget(target);
        price.forEach((id, amount) -> {
            var aspect = aspect(level, id);
            for (int i = 0; i < amount; i++) sources.drain(level, aspect, 0);
        });
        return true;
    }

    private List<BlockPos> scan(ServerLevel level) {
        List<BlockPos> found = new ArrayList<>();
        for (int x = SectionPos.blockToSectionCoord(center.getX() - RANGE); x <= SectionPos.blockToSectionCoord(center.getX() + RANGE); x++) {
            for (int z = SectionPos.blockToSectionCoord(center.getZ() - RANGE); z <= SectionPos.blockToSectionCoord(center.getZ() + RANGE); z++) {
                var chunk = level.getChunkSource().getChunkNow(x, z);
                if (chunk == null) continue;
                for (BlockPos pos : chunk.getBlockEntities().keySet()) {
                    BlockPos off = pos.subtract(center);
                    if (Math.max(Math.abs(off.getX()), Math.max(Math.abs(off.getY()), Math.abs(off.getZ()))) <= RANGE && !pos.equals(center)
                            && level.getCapability(AspectCapabilities.CONTAINER, pos, null) instanceof IAspectSource) found.add(pos);
                }
            }
        }
        return found;
    }
}
