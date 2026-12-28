package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.blockentity.MasterRitualStoneBlockEntity;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.kragnoth.bloodforge.rite.Confession;
import com.kragnoth.bloodforge.rite.SanguineInfusion;
import com.kragnoth.bloodforge.rite.Tolling;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.warp.WarpLedger;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class RiteTests {
    private static final BlockPos MIDDLE = new BlockPos(5, 1, 5);

    private RiteTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("rite_confession", RiteTests::confession);
        tests.put("rite_sanguine_infusion", RiteTests::infusion);
        tests.put("rite_tolling", RiteTests::tolling);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static void block(GameTestHelper h, BlockPos at, String id) {
        h.setBlock(at, BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)));
    }

    /** 80 warp, 5 of it permanent: four fights, and the permanent part stays. */
    private static void confession(GameTestHelper h) {
        block(h, MIDDLE, "neovitae:alchemy_array");
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "penitent"));
        player.snapTo(h.absoluteVec(new Vec3(8.5, 1, 5.5)));
        h.getLevel().addNewPlayer(player);
        player.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.DIAMOND_HELMET));
        WarpLedger.change(player, 5, WarpType.PERMANENT);
        WarpLedger.change(player, 60, WarpType.NORMAL);
        WarpLedger.change(player, 15, WarpType.TEMPORARY);
        ItemStack gem = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("neovitae:spiritus_gem_petty")));
        SpiritusHelper.fillSpiritus(gem, SpiritusType.RAW, 50, true);
        double filled = SpiritusHelper.getSpiritus(gem, SpiritusType.RAW);
        player.setItemInHand(InteractionHand.MAIN_HAND, gem);
        player.setShiftKeyDown(true);
        BlockPos at = h.absolutePos(MIDDLE);
        CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, at, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        int[] left = {50, 25, 10, 5};
        int[] won = {0};
        h.succeedWhen(() -> {
            for (var shadow : Confession.shadows(player.getUUID())) {
                check(h, shadow.getItemBySlot(EquipmentSlot.HEAD).is(Items.DIAMOND_HELMET), "wrong armour");
                shadow.kill(h.getLevel());
                int total = WarpLedger.state(player).total();
                h.assertTrue(won[0] < 4 && total == left[won[0]], Component.literal("after fight " + (won[0] + 1) + " warp is " + total));
                won[0]++;
            }
            check(h, won[0] == 4, "fights won: " + won[0]);
            check(h, WarpLedger.state(player).get(WarpType.PERMANENT) == 5, "permanent warp changed");
            double used = filled - SpiritusHelper.getSpiritus(player.getMainHandItem(), SpiritusType.RAW);
            check(h, Math.abs(used - 40) < 0.01, "Spiritus used: " + used);
            check(h, h.getLevel().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, player.getBoundingBox().inflate(12)).isEmpty(), "the shadow dropped something");
            player.discard();
        });
    }

    private static void infusion(GameTestHelper h) {
        block(h, MIDDLE, "thaumaturge:infusion_matrix");
        block(h, MIDDLE.east(4), "neovitae:ara_vitae");
        var altar = h.getBlockEntity(MIDDLE.east(4), AraVitaeTile.class);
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
        var stone = h.getBlockEntity(MIDDLE, MasterRitualStoneBlockEntity.class);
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
}
