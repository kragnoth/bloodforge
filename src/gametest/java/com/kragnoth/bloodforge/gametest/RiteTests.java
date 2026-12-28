package com.kragnoth.bloodforge.gametest;

import net.minecraft.world.level.Level;
import net.minecraft.world.entity.EntityType;
import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.common.NeoForge;
import com.kragnoth.bloodforge.config.Feature;
import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.blockentity.MasterRitualStoneBlockEntity;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.breakinblocks.neovitae.common.blockentity.DungeonControllerBlockEntity;
import com.breakinblocks.neovitae.common.blockentity.DungeonSealBlockEntity;
import com.breakinblocks.neovitae.structures.DungeonSynthesizer;
import com.kragnoth.bloodforge.rite.Duel;
import com.kragnoth.bloodforge.rite.EmptySuit;
import com.kragnoth.bloodforge.rite.SanguineInfusion;
import com.kragnoth.bloodforge.rite.Tolling;
import com.kragnoth.bloodforge.wing.EldritchWing;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.Vec3i;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.Container;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.decoration.ArmorStand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class RiteTests {
    private static final BlockPos MIDDLE = new BlockPos(5, 1, 5);

    private RiteTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("rite_confession", RiteTests::confession);
        tests.put("rite_sanguine_infusion", RiteTests::infusion);
        if (Feature.EMPTY_SUIT.available()) tests.put("rite_empty_suit", RiteTests::emptySuit);
        tests.put("rite_eldritch_wing", RiteTests::eldritchWing);
        tests.put("rite_tolling", RiteTests::tolling);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, message);
    }

    private static void block(GameTestHelper h, BlockPos at, String id) {
        h.setBlock(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)));
    }

    /** 80 warp, 5 of it permanent: four fights, and the permanent part stays. */
    private static void confession(GameTestHelper h) {
        block(h, MIDDLE, "neovitae:alchemy_array");
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "penitent"));
        player.moveTo(h.absoluteVec(new Vec3(8.5, 1, 5.5)));
        h.getLevel().addNewPlayer(player);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        WarpHelper.addWarp(player, 5, WarpType.PERMANENT);
        WarpHelper.addWarp(player, 60, WarpType.NORMAL);
        WarpHelper.addWarp(player, 15, WarpType.TEMPORARY);
        ItemStack gem = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("neovitae:spiritus_gem_petty")));
        SpiritusHelper.fillSpiritus(gem, SpiritusType.RAW, 50, true);
        double filled = SpiritusHelper.getSpiritus(gem, SpiritusType.RAW);
        player.setItemInHand(InteractionHand.MAIN_HAND, gem);
        player.setShiftKeyDown(true);
        BlockPos at = h.absolutePos(MIDDLE);
        CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, at, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        int[] left = {50, 25, 10, 5};
        int[] won = {0};
        h.succeedWhen(() -> {
            for (var shadow : Duel.foes(player.getUUID())) {
                check(h, shadow.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET), "wrong armour");
                check(h, NeoForge.EVENT_BUS.post(new PlayerInteractEvent.EntityInteract(player, InteractionHand.MAIN_HAND, shadow)).isCanceled(), "the shadow can be sheared");
                check(h, NeoForge.EVENT_BUS.post(new LivingConversionEvent.Pre(shadow, EntityType.ZOMBIE, timer -> {})).isCanceled(), "the shadow can drown");
                check(h, NeoForge.EVENT_BUS.post(new EntityTravelToDimensionEvent(shadow, Level.NETHER)).isCanceled(), "the shadow can use portals");
                shadow.kill();
                var warp = WarpHelper.getWarp(player);
                int total = warp.get(WarpType.NORMAL) + warp.get(WarpType.TEMPORARY) + warp.get(WarpType.PERMANENT);
                h.assertTrue(won[0] < 4 && total == left[won[0]], "after fight " + (won[0] + 1) + " warp is " + total);
                won[0]++;
            }
            check(h, won[0] == 4, "fights won: " + won[0]);
            check(h, WarpHelper.getWarp(player).get(WarpType.PERMANENT) == 5, "permanent warp changed");
            double used = filled - SpiritusHelper.getSpiritus(player.getMainHandItem(), SpiritusType.RAW);
            check(h, Math.abs(used - 40) < 0.01, "Spiritus used: " + used);
            check(h, h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(12)).isEmpty(), "the shadow dropped something");
            player.discard();
        });
    }

    private static void infusion(GameTestHelper h) {
        block(h, MIDDLE, "thaumaturge:infusion_matrix");
        block(h, MIDDLE.east(4), "neovitae:ara_vitae");
        var altar = h.<AraVitaeTile>getBlockEntity(MIDDLE.east(4));
        check(h, !SanguineInfusion.soothe(h.getLevel(), h.absolutePos(MIDDLE)), "soothed without blood");
        altar.addSacrificeEV(5000, false);
        boolean[] done = {false};
        h.succeedWhen(() -> {
            int before = altar.getMainTank();
            check(h, done[0] || before >= 500, "altar holds " + before);
            if (!done[0]) check(h, SanguineInfusion.soothe(h.getLevel(), h.absolutePos(MIDDLE)) && altar.getMainTank() == before - 500, "didn't pay");
            done[0] = true;
        });
    }

    private static void tolling(GameTestHelper h) {
        check(h, Tolling.beat(1) == 80 && Tolling.beat(30) == 90 && Tolling.beat(200) == 200, "wrong beats");
        block(h, MIDDLE, "neovitae:master_ritual_stone");
        var stone = h.<MasterRitualStoneBlockEntity>getBlockEntity(MIDDLE);
        UUID owner = UUID.randomUUID();
        stone.setOwner(owner);
        var anima = AnimaHelper.getAnima(owner);
        anima.add(AnimaTicket.create(1000), 1_000_000);
        Tolling.settle(stone, 2000, true);
        check(h, anima.getCurrentEV() == 1200, "on the beat: " + anima.getCurrentEV());
        Tolling.settle(stone, 2200, false);
        check(h, anima.getCurrentEV() == 1000, "off the beat: " + anima.getCurrentEV());
        check(h, ((Tolling.Stone) stone).bloodforge$sinceBeat() == -1, "a beat without a ritual");
        block(h, MIDDLE.east(), "create:peculiar_bell");
        h.succeed();
    }

    private static void emptySuit(GameTestHelper h) {
        block(h, MIDDLE, "neovitae:alchemy_array");
        BlockPos at = h.absolutePos(MIDDLE);
        var stand = new ArmorStand(h.getLevel(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5);
        String[] pieces = {"helmet", "chestplate", "leggings", "boots"};
        for (int i = 0; i < 4; i++) stand.setItemSlot(Duel.WORN[i], new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("creativeengineering:foundry_plate_" + pieces[i]))));
        h.getLevel().addFreshEntity(stand);
        ServerPlayer player = player(h, "squire");
        var anima = AnimaHelper.getAnima(player);
        anima.add(AnimaTicket.create(6000), 1_000_000);
        ItemStack crystals = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("neovitae:spiritus_invictus_shard")), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, crystals);
        use(player, at);
        check(h, anima.getCurrentEV() == 6000 && crystals.getCount() == 2, "paid before the fight");
        int[] fought = {0};
        h.succeedWhen(() -> {
            for (var foe : Duel.foes(player.getUUID())) {
                check(h, foe.getItemBySlot(EquipmentSlot.CHEST).is(stand.getItemBySlot(EquipmentSlot.CHEST).getItem()), "wrong suit");
                check(h, anima.getCurrentEV() == 1000 && crystals.getCount() == 1, "price: " + anima.getCurrentEV() + ", " + crystals.getCount());
                check(h, foe.getAttributeValue(Attributes.EXPLOSION_KNOCKBACK_RESISTANCE) >= 0.5, "no set bonus");
                foe.kill();
                fought[0]++;
            }
            check(h, fought[0] == 1, "fights: " + fought[0]);
            var modifiers = stand.getItemBySlot(EquipmentSlot.CHEST).get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers();
            check(h, modifiers.stream().anyMatch(m -> m.attribute().is(Attributes.MAX_HEALTH)) && modifiers.stream().anyMatch(m -> m.attribute().is(Attributes.ARMOR)), "aspect or armour missing");
            EmptySuit.seat(stand.getItemBySlot(EquipmentSlot.CHEST), SpiritusType.VINDICTA);
            check(h, stand.getItemBySlot(EquipmentSlot.CHEST).get(DataComponents.ATTRIBUTE_MODIFIERS).modifiers().size() == modifiers.size(), "aspects stack");
            player.discard();
        });
    }

    /** Both rooms load with their doorways open, and the key opens a real seal onto one of them. */
    private static void eldritchWing(GameTestHelper h) {
        var level = h.getLevel();
        for (String name : EldritchWing.ROOMS) {
            var room = level.getStructureManager().get(ResourceLocation.parse("bloodforge:eldritch_wing/" + name));
            check(h, room.isPresent() && room.get().getSize().equals(new Vec3i(17, 13, 17)), name + " is missing");
        }
        // Placing a room stops its chunks being forced, which freezes any test there.
        BlockPos controller = h.absolutePos(MIDDLE).offset(-200, 150, -200);
        BlockPos door = controller.north(4);
        BlockPos seal = door.north().above(2);
        level.setBlockAndUpdate(controller, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("neovitae:dungeon_controller")).defaultBlockState());
        level.setBlockAndUpdate(seal, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("neovitae:dungeon_seal")).defaultBlockState());
        ((DungeonControllerBlockEntity) level.getBlockEntity(controller)).setDungeonSynthesizer(new DungeonSynthesizer());
        ((DungeonSealBlockEntity) level.getBlockEntity(seal)).initialize(controller, door, Direction.NORTH, "default", List.of(ResourceLocation.parse("neovitae:room_pools/standard/standard_rooms")));
        ServerPlayer player = player(h, "delver");
        player.moveTo(Vec3.atCenterOf(seal.south(2)));
        ItemStack keys = new ItemStack(EldritchWing.KEY.get(), 2);
        player.setItemInHand(InteractionHand.MAIN_HAND, keys);
        use(player, seal);
        check(h, keys.getCount() == 1, "key not used");
        check(h, WarpHelper.getWarp(player).get(WarpType.TEMPORARY) == 3, "no warp");
        for (int x = -1; x <= 1; x++) {
            for (int y = -1; y <= 1; y++) check(h, level.getBlockState(seal.offset(x, y, 0)).isAir(), "doorway blocked");
        }
        check(h, BuiltInRegistries.BLOCK.getKey(level.getBlockState(seal.north(3).below(2)).getBlock()).getNamespace().equals("thaumaturge"), "no eldritch floor");
        int chests = 0, seals = 0;
        for (BlockPos pos : BlockPos.betweenClosed(seal.offset(-10, -5, -19), seal.offset(10, 10, 0))) {
            if (level.getBlockEntity(pos) instanceof ChestBlockEntity chest) {
                chests++;
                chest.unpackLootTable(player);
                check(h, !chest.isEmpty(), "empty chest");
            }
            if (level.getBlockEntity(pos) instanceof DungeonSealBlockEntity) seals++;
        }
        check(h, chests > 0 && seals == 3, "chests " + chests + ", onward seals " + seals);
        player.discard();
        // Left standing, the room shades the crops of the tests below it.
        AABB room = AABB.encapsulatingFullBlocks(seal.offset(-10, -5, -19), controller.offset(10, 10, 10));
        level.getEntitiesOfClass(Entity.class, room).forEach(Entity::discard);
        for (BlockPos pos : BlockPos.betweenClosedStream(room).toList()) {
            if (level.getBlockEntity(pos) instanceof Container container) container.clearContent();
            level.setBlock(pos, Blocks.AIR.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
        }
        h.succeed();
    }

    private static ServerPlayer player(GameTestHelper h, String name) {
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), name));
        player.moveTo(h.absoluteVec(new Vec3(8.5, 1, 5.5)));
        h.getLevel().addNewPlayer(player);
        player.setShiftKeyDown(true);
        return player;
    }

    private static void use(ServerPlayer player, BlockPos at) {
        CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, at, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }
}
