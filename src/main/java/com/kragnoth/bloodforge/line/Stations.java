package com.kragnoth.bloodforge.line;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LevelAccessor;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.OnDatapackSyncEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.Nullable;

import java.util.HashMap;
import java.util.Map;

public final class Stations {
    private static final Map<LevelAccessor, Map<BlockPos, Station>> KNOWN = new HashMap<>();

    private Stations() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> {
            for (StepKind kind : StepKind.values()) {
                event.register(Registries.RECIPE_TYPE, kind.getId(), kind::getType);
                event.register(Registries.RECIPE_SERIALIZER, kind.getId(), kind::getSerializer);
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            synchronized (KNOWN) {
                KNOWN.remove(event.getLevel());
            }
        });
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            for (StepKind kind : StepKind.values()) event.sendRecipes(kind.getType());
        });
    }

    /** Create looks for a machine two blocks above a belt or depot; this answers when there isn't one of its own. */
    public static @Nullable BeltProcessingBehaviour find(BlockGetter reader, BlockPos above) {
        if (!(reader instanceof Level level)) return null;
        BlockPos line = above.below(2);
        synchronized (KNOWN) {
            Map<BlockPos, Station> stations = KNOWN.computeIfAbsent(level, key -> new HashMap<>());
            Station known = stations.get(line);
            if (known != null && known.stands() && known.kind.feature.on()) return known;
            Station found = look(level, line, level.getBlockEntity(above));
            if (found != null) stations.put(line.immutable(), found);
            else if (known != null) stations.remove(line);
            return found;
        }
    }

    private static @Nullable Station look(Level level, BlockPos line, @Nullable BlockEntity above) {
        if (BlockEntityBehaviour.get(level, line, TransportedItemStackHandlerBehaviour.TYPE) == null) return null;
        Station station = null;
        if (Feature.CHALK_CIRCLES.on()) station = NeoVitaeStations.circle(level, line);
        if (station == null && Feature.HELLFIRE_GATE.on()) station = NeoVitaeStations.gate(above, level, line);
        if (station == null && Feature.PEDESTAL_STATION.on()) station = PedestalStation.find(level, line);
        return station;
    }
}
