package com.kragnoth.bloodforge.metal;

import dev.ftb.mods.ftbultimine.api.FTBUltimineAPI;
import dev.ftb.mods.ftbultimine.api.blockbreaking.BlockBreakHandler;
import dev.ftb.mods.ftbultimine.api.neoforge.FTBUltimineEvent;
import dev.ftb.mods.ftbultimine.api.shape.Shape;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.neoforged.bus.api.IEventBus;

import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

/** Notes who is digging with FTB Ultimine. It breaks no block itself. */
final class UltimineDig implements BlockBreakHandler {
    /** The tick each player's dig belongs to: one that ends in an error doesn't outlast it. */
    private static final Map<UUID, Long> DIGS = new ConcurrentHashMap<>();

    private UltimineDig() {}

    static void register(IEventBus bus) {
        bus.addListener((FTBUltimineEvent.RegisterBlockBreakHandler event) -> event.getEventData().registerHandler(new UltimineDig()));
    }

    static boolean busy(Player player) {
        if (player.level().isClientSide()) return FTBUltimineAPI.api().currentBlockSelection(player).filter(blocks -> !blocks.isEmpty()).isPresent();
        Long tick = DIGS.get(player.getUUID());
        return tick != null && tick == player.level().getGameTime();
    }

    @Override
    public Result breakBlock(Player player, BlockPos pos, BlockState state, Shape shape, BlockHitResult hit) {
        DIGS.put(player.getUUID(), player.level().getGameTime());
        return Result.PASS;
    }

    @Override
    public void postBreak(Player player) {
        DIGS.remove(player.getUUID());
    }
}
