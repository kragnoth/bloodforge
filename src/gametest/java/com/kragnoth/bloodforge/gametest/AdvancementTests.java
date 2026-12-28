package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.Deeds;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.metal.Alloy;
import com.kragnoth.bloodforge.metal.SuitPlating;
import com.mojang.authlib.GameProfile;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Map;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;

final class AdvancementTests {
    private static final List<String> DEEDS = List.of("melted_mob", "spout_cast", "quenched", "soothed_infusion", "rang_on_beat", "geared_ritual", "beat_shadow", "beat_suit", "eased_warp",
            "opened_wing", "lit_lantern", "saved_by_lantern");

    private AdvancementTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("advancements_are_reachable", AdvancementTests::reachable);
    }

    /** Everything but the crosses and loams, which other mods' triggers report. */
    private static void reachable(GameTestHelper h) {
        // Fake players earn nothing, but their connection keeps quiet.
        var profile = new GameProfile(UUID.randomUUID(), "achiever");
        var player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), profile, ClientInformation.createDefault());
        player.connection = new FakePlayer(h.getLevel(), profile).connection;
        var manager = h.getLevel().getServer().getAdvancements();
        var all = new TreeSet<String>();
        for (var holder : manager.getAllAdvancements()) {
            if (!holder.id().getNamespace().equals(Bloodforge.MOD_ID)) continue;
            all.add(holder.id().getPath());
            h.assertTrue(manager.tree().get(holder.id()) != null, Component.literal(holder.id() + " has no place in the tree"));
        }
        h.assertTrue(all.size() == 31, Component.literal(all.size() + " advancements: " + all));
        DEEDS.forEach(deed -> Deeds.done(player, deed));
        for (Item item : BuiltInRegistries.ITEM) {
            Identifier id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(Bloodforge.MOD_ID) || id.toString().equals("neovitae:ara_vitae")) show(player, new ItemStack(item));
        }
        if (Feature.SUIT_PLATING.available()) {
            ItemStack plated = new ItemStack(Items.IRON_CHESTPLATE);
            plated.set(SuitPlating.PLATING, Alloy.AURIC_THAUMIUM);
            show(player, plated);
        }
        all.removeIf(name -> player.getAdvancements().getOrStartProgress(manager.get(Bloodforge.id(name))).isDone());
        h.assertTrue(all.equals(new TreeSet<>(List.of("farm/aura_bloom", "farm/demon_loam", "farm/sanguine_lily", "farm/tainted_loam"))), Component.literal("still open: " + all));
        h.succeed();
    }

    private static void show(ServerPlayer player, ItemStack stack) {
        player.getInventory().setItem(0, stack);
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), stack);
    }
}
