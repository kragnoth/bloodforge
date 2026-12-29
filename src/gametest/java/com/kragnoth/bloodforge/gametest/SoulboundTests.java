package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.lantern.LastLantern;
import com.mojang.authlib.GameProfile;
import com.stal111.forbidden_arcanus.common.item.modifier.BuiltInItemModifiers;
import com.stal111.forbidden_arcanus.common.item.modifier.ModifierHelper;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.player.PlayerEvent;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class SoulboundTests {
    private SoulboundTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("soulbound_returns_once", SoulboundTests::once);
        tests.put("soulbound_stays_when_saved", SoulboundTests::saved);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static ServerPlayer owner(GameTestHelper h) {
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "owner"));
        ItemStack sword = new ItemStack(Items.DIAMOND_SWORD);
        ModifierHelper.setModifier(sword, h.getLevel().holderOrThrow(BuiltInItemModifiers.SOULBOUND));
        player.getInventory().setItem(5, sword);
        return player;
    }

    private static int count(ServerPlayer player, Item item) {
        int count = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) {
            if (player.getInventory().getItem(i).is(item)) count += player.getInventory().getItem(i).getCount();
        }
        return count;
    }

    private static boolean dies(GameTestHelper h, ServerPlayer player) {
        return !CommonHooks.onLivingDeath(player, h.getLevel().damageSources().generic());
    }

    private static void respawn(ServerPlayer player, boolean leavingTheEnd) {
        NeoForge.EVENT_BUS.post(new PlayerEvent.PlayerRespawnEvent(player, leavingTheEnd));
    }

    private static void once(GameTestHelper h) {
        ServerPlayer player = owner(h);
        check(h, dies(h, player) && count(player, Items.DIAMOND_SWORD) == 0, "not taken at death");
        respawn(player, false);
        check(h, player.getInventory().getItem(5).is(Items.DIAMOND_SWORD), "not returned");
        player.getInventory().setItem(5, new ItemStack(Items.APPLE));
        respawn(player, true);
        check(h, count(player, Items.DIAMOND_SWORD) == 0 && count(player, Items.APPLE) == 1, "returned again on leaving the End");

        player = owner(h);
        check(h, dies(h, player), "lives");
        player.getInventory().setItem(5, new ItemStack(Items.APPLE));
        respawn(player, false);
        check(h, count(player, Items.DIAMOND_SWORD) == 1 && count(player, Items.APPLE) == 1, "overwrote a slot in use");
        h.succeed();
    }

    private static void saved(GameTestHelper h) {
        ServerPlayer player = owner(h);
        for (EventPriority when : new EventPriority[]{EventPriority.NORMAL, EventPriority.LOWEST}) {
            Consumer<LivingDeathEvent> charm = event -> {
                if (event.getEntity().getUUID().equals(player.getUUID())) event.setCanceled(true);
            };
            NeoForge.EVENT_BUS.addListener(when, false, LivingDeathEvent.class, charm);
            try {
                check(h, !dies(h, player), "died");
            } finally {
                NeoForge.EVENT_BUS.unregister(charm);
            }
            // the last listener of all prevents it after everyone looked: the sword then waits for the next respawn
            if (when == EventPriority.LOWEST) respawn(player, false);
            check(h, count(player, Items.DIAMOND_SWORD) == 1, "lost when saved at " + when);
        }
        if (Feature.LAST_LANTERN.available()) {
            player.setItemInHand(InteractionHand.OFF_HAND, LastLantern.LANTERN.toStack());
            player.getOffhandItem().set(LastLantern.VIS, 5);
            check(h, !dies(h, player), "the lantern didn't save");
            check(h, count(player, Items.DIAMOND_SWORD) == 1, "lost when the lantern saved");
        }
        h.succeed();
    }
}
