package com.kragnoth.bloodforge.wing;

import com.kragnoth.bloodforge.Deeds;
import com.breakinblocks.neovitae.common.blockentity.DungeonSealBlockEntity;
import com.breakinblocks.neovitae.structures.DungeonRoom;
import com.breakinblocks.neovitae.structures.DungeonRoomRegistry;
import com.breakinblocks.neovitae.api.ritual.AreaDescriptor;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLLoadCompleteEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.apache.commons.lang3.tuple.Pair;

import java.util.List;

/** Rooms from the Outer Lands inside NeoVitae's Endless Dungeon. */
public final class EldritchWing {
    public static final ResourceLocation POOL = Bloodforge.id("room_pools/eldritch_wing");
    public static final List<String> ROOMS = List.of("crab_nest", "guardian_hall");
    private static final int WARP = 3;
    private static final int WARP_RANGE = 16;

    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bloodforge.MOD_ID);
    public static final DeferredItem<EldritchKey> KEY = ITEMS.register("eldritch_key", EldritchKey::new);

    private EldritchWing() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().location().equals(Bloodforge.id("bloodforge")) && Feature.ELDRITCH_WING.on()) event.accept(KEY.get());
        });
        modBus.addListener((FMLLoadCompleteEvent event) -> event.enqueueWork(EldritchWing::addRooms));
        NeoForge.EVENT_BUS.addListener(EldritchWing::unlock);
    }

    private static void addRooms() {
        for (String name : ROOMS) {
            ResourceLocation id = Bloodforge.id("eldritch_wing/" + name);
            DungeonRoom room = new DungeonRoom().addStructure(id.toString(), BlockPos.ZERO)
                    .addAreaDescriptor(new AreaDescriptor.Rectangle(BlockPos.ZERO, 17, 13, 17))
                    .addDoor(new BlockPos(8, 2, 0), Direction.NORTH, "default", 1)
                    .addDoor(new BlockPos(16, 2, 8), Direction.EAST, "default", 1)
                    .addDoor(new BlockPos(8, 2, 16), Direction.SOUTH, "default", 1)
                    .addDoor(new BlockPos(0, 2, 8), Direction.WEST, "default", 1)
                    .addNormalRoomPool(1, ResourceLocation.fromNamespaceAndPath("neovitae", "room_pools/standard/standard_rooms"))
                    .addSpecialRoomPool(1, ResourceLocation.fromNamespaceAndPath("neovitae", "room_pools/special/mine_entrances"))
                    .addSpecialRoomPool(1, ResourceLocation.fromNamespaceAndPath("neovitae", "room_pools/standard/mine_key"));
            DungeonRoomRegistry.registerDungeonRoom(id, room, 0);
        }
        DungeonRoomRegistry.registerDungeonRoomPool(POOL, ROOMS.stream().map(name -> Pair.of(Bloodforge.id("eldritch_wing/" + name), 1)).toList());
    }

    private static void unlock(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getItemStack().getItem() instanceof EldritchKey key) || !(event.getLevel().getBlockEntity(event.getPos()) instanceof DungeonSealBlockEntity seal)) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(event.getEntity() instanceof ServerPlayer player) || !Feature.ELDRITCH_WING.on()) return;
        if (seal.requestRoomFromControllerWithKey(player, key) != DungeonSealBlockEntity.SealResult.OPENED) {
            player.displayClientMessage(Component.translatable("message.bloodforge.eldritch_wing.shut"), true);
            return;
        }
        Deeds.done(player, "opened_wing");
        event.getItemStack().consume(1, player);
        for (ServerPlayer near : player.level().getEntitiesOfClass(ServerPlayer.class, new AABB(event.getPos()).inflate(WARP_RANGE))) WarpHelper.addWarp(near, WARP, WarpType.TEMPORARY);
    }
}
