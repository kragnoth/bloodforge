package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.kragnoth.bloodforge.lantern.Flame;
import com.kragnoth.bloodforge.lantern.LanternItem;
import com.kragnoth.bloodforge.lantern.LastLantern;
import com.leclowndu93150.thaumaturge.api.items.GogglesAccess;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import net.neoforged.neoforge.transfer.access.ItemAccess;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class LanternTests {
    private LanternTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("lantern_fills_and_burns", LanternTests::fillsAndBurns);
        tests.put("lantern_saves_once", LanternTests::savesOnce);
        tests.put("lantern_relights_at_altar", LanternTests::altar);
        tests.put("lantern_recipe_loads", LanternTests::recipe);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static ServerPlayer bearer(GameTestHelper h) {
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "bearer"));
        h.getLevel().addNewPlayer(player);
        player.snapTo(h.absoluteVec(new Vec3(5.5, 1, 5.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, LastLantern.LANTERN.toStack());
        return player;
    }

    private static int pour(ServerPlayer player, String fluid, int amount) {
        var tank = ItemAccess.forPlayerInteraction(player, InteractionHand.MAIN_HAND).getCapability(Capabilities.Fluid.ITEM);
        try (Transaction tx = Transaction.openRoot()) {
            int filled = tank.insert(FluidResource.of(BuiltInRegistries.FLUID.getValue(Identifier.parse(fluid))), amount, tx);
            tx.commit();
            return filled;
        }
    }

    private static void fillsAndBurns(GameTestHelper h) {
        ServerPlayer player = bearer(h);
        check(h, pour(player, "minecraft:water", 100) == 0, "takes water");
        check(h, pour(player, "neovitae:essentia_vitae_source", 3000) == 2000, "wrong capacity");
        check(h, pour(player, "creativeengineering:diesel", 100) == 0, "mixes fuels");
        check(h, LanternItem.flame(player.getMainHandItem()) == Flame.BLOOD, "not burning blood");
        Mob mob = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(8, 1, 8));
        h.succeedWhen(() -> {
            NeoForge.EVENT_BUS.post(new PlayerTickEvent.Post(player));
            check(h, mob.hasEffect(MobEffects.GLOWING), "mob not outlined");
            check(h, h.getLevel().getMaxLocalRawBrightness(BlockPos.containing(player.getEyePosition())) >= 12, "no light");
            int left = player.getMainHandItem().get(LastLantern.FLUID).getAmount();
            check(h, left < 2000, "never burns");
            var stack = player.getMainHandItem();
            stack.remove(LastLantern.FLUID);
            stack.set(LastLantern.VIS, 5);
            check(h, GogglesAccess.wearsRevealingGear(player), "vis reveals nothing");
            check(h, LastLantern.holdsBackTaint(h.getLevel(), player.blockPosition().east(5)), "vis holds back no taint");
            player.discard();
        });
    }

    private static void savesOnce(GameTestHelper h) {
        ServerPlayer player = bearer(h);
        pour(player, "creativeengineering:diesel", 500);
        check(h, LanternItem.flame(player.getMainHandItem()) == Flame.FUEL, "not burning diesel");
        var hit = h.getLevel().damageSources().generic();
        check(h, CommonHooks.onLivingDeath(player, hit), "didn't save");
        check(h, LanternItem.flame(player.getMainHandItem()) == Flame.OUT, "still lit");
        check(h, pour(player, "creativeengineering:diesel", 500) == 0, "fills while out");
        check(h, !CommonHooks.onLivingDeath(player, hit), "saved twice");
        player.setItemInHand(InteractionHand.OFF_HAND, LastLantern.LANTERN.toStack());
        player.getOffhandItem().set(LastLantern.VIS, 5);
        check(h, CommonHooks.onLivingDeath(player, hit), "the spare in the other hand didn't save");
        player.setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY);

        BlockPos burner = new BlockPos(3, 1, 3);
        var block = BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:blaze_burner")).defaultBlockState();
        h.setBlock(burner, block.setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.KINDLED));
        BlockPos at = h.absolutePos(burner);
        CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, at, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        check(h, LanternItem.flame(player.getMainHandItem()) == Flame.NONE, "not relit at the burner");
        check(h, pour(player, "creativeengineering:diesel", 500) == 500, "won't fill again");
        player.discard();
        h.succeed();
    }

    private static void altar(GameTestHelper h) {
        ServerPlayer player = bearer(h);
        ItemStack stack = player.getMainHandItem();
        stack.set(LastLantern.BURNT_OUT, Flame.BLOOD);
        BlockPos at = new BlockPos(3, 1, 3);
        h.setBlock(at, BuiltInRegistries.BLOCK.getValue(Identifier.parse("neovitae:ara_vitae")));
        var altar = h.getBlockEntity(at, AraVitaeTile.class);
        BlockPos pos = h.absolutePos(at);
        var click = new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false);
        CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, click);
        check(h, LanternItem.flame(stack) == Flame.OUT, "relit at an empty altar");
        altar.addSacrificeEV(5000, false);
        h.succeedWhen(() -> {
            CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, pos, click);
            check(h, LanternItem.flame(stack) == Flame.NONE, "not relit, altar holds " + altar.getMainTank());
            player.discard();
        });
    }

    private static void recipe(GameTestHelper h) {
        var recipes = h.getLevel().getServer().getRecipeManager().getRecipes();
        long found = recipes.stream().filter(r -> r.id().identifier().getPath().startsWith("last_lantern/")).count();
        check(h, found == 2, "recipes loaded: " + found);
        h.succeed();
    }
}
