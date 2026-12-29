package com.kragnoth.bloodforge.line;

import com.kragnoth.bloodforge.Bloodforge;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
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

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

public final class Stations {
    private static final Map<LevelAccessor, Map<BlockPos, Spot>> KNOWN = new ConcurrentHashMap<>();

    private static final int FORGOTTEN_AFTER = 200;

    private Stations() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((RegisterEvent event) -> {
            for (StepKind kind : StepKind.values()) {
                event.register(Registries.RECIPE_TYPE, kind.getId(), kind::getType);
                event.register(Registries.RECIPE_SERIALIZER, kind.getId(), kind::getSerializer);
            }
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> {
            KNOWN.remove(event.getLevel());
        });
        NeoForge.EVENT_BUS.addListener((OnDatapackSyncEvent event) -> {
            for (StepKind kind : StepKind.values()) event.sendRecipes(kind.getType());
        });
    }

    /** Create looks for a machine two blocks above a belt or depot; this answers when there isn't one of its own. */
    public static @Nullable BeltProcessingBehaviour find(BlockGetter reader, BlockPos above) {
        if (!(reader instanceof Level level)) return null;
        BlockPos line = above.below(2);
        Map<BlockPos, Spot> spots = KNOWN.get(level);
        Spot known = spots == null ? null : spots.get(line);
        List<Station> stations = look(level, line, level.getBlockEntity(above), known == null ? List.of() : known.stations);
        if (stations.isEmpty()) return null;
        // Only the server keeps progress, so other levels need no memory.
        if (!(level instanceof ServerLevel)) return new Spot(stations);
        long now = level.getGameTime();
        if (known == null) {
            known = new Spot(stations);
            spots = KNOWN.computeIfAbsent(level, key -> new HashMap<>());
            spots.values().removeIf(spot -> now - spot.asked > FORGOTTEN_AFTER);
            spots.put(line.immutable(), known);
        }
        known.stations = stations;
        known.asked = now;
        return known;
    }

    private static List<Station> look(Level level, BlockPos line, @Nullable BlockEntity above, List<Station> known) {
        List<Station> found = new ArrayList<>(4);
        for (StepKind kind : StepKind.values()) {
            if (!kind.feature.on()) continue;
            BlockEntity block = switch (kind) {
                case CHALK_CIRCLE -> NeoVitaeStations.circle(level, line);
                case HELLFIRE_GATE -> NeoVitaeStations.gate(above);
                case PEDESTAL -> PedestalStation.find(level, line);
                case HEPHAESTUS_FORGE -> ForgeStation.find(above);
            };
            if (block == null) continue;
            Station station = null;
            for (Station old : known) {
                if (old.kind == kind && old.block == block) station = old;
            }
            if (station == null) station = switch (kind) {
                case PEDESTAL -> new PedestalStation(level, line, block);
                case HEPHAESTUS_FORGE -> new ForgeStation(level, line, block);
                case CHALK_CIRCLE, HELLFIRE_GATE -> NeoVitaeStations.station(kind, level, line, block);
            };
            found.add(station);
        }
        return found.isEmpty() || BlockEntityBehaviour.get(level, line, TransportedItemStackHandlerBehaviour.TYPE) == null ? List.of() : found;
    }

    /** Everything that can work the same place on a line; whichever has a recipe for the item takes it. */
    private static final class Spot extends BeltProcessingBehaviour {
        private List<Station> stations;
        private long asked;

        Spot(List<Station> stations) {
            super(null);
            this.stations = stations;
            whenItemEnters((item, handler) -> {
                this.stations.forEach(station -> station.progress = 0);
                return this.stations.stream().anyMatch(station -> station.recipe(item.stack) != null) ? ProcessingResult.HOLD : ProcessingResult.PASS;
            });
            whileItemHeld((item, handler) -> {
                for (Station station : this.stations) {
                    StepRecipe recipe = station.recipe(item.stack);
                    if (recipe != null) return station.work(recipe, item, handler);
                }
                return ProcessingResult.PASS;
            });
        }
    }
}
