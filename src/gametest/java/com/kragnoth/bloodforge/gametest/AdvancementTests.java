package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.Deeds;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.metal.Alloy;
import com.kragnoth.bloodforge.metal.SuitPlating;
import com.kragnoth.cultivar.api.CultivarRegistries;
import com.kragnoth.cultivar.api.plant.Plant;
import com.kragnoth.cultivar.content.ledger.Knowledge;
import com.mojang.authlib.GameProfile;
import net.minecraft.advancements.CriteriaTriggers;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;
import java.util.function.Consumer;

final class AdvancementTests {
    private static final List<String> DEEDS = List.of("spout_cast", "quenched", "soothed_infusion", "rang_on_beat", "beat_shadow", "beat_suit", "eased_warp",
            "opened_wing", "lit_lantern", "saved_by_lantern");

    private AdvancementTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("advancements_are_reachable", AdvancementTests::reachable);
    }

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
            h.assertTrue(manager.tree().get(holder.id()) != null, holder.id() + " has no place in the tree");
        }
        h.assertTrue(all.size() == 29, all.size() + " advancements: " + all);
        // In the level, so that the smeltery finds someone to credit.
        player.moveTo(h.absoluteVec(new Vec3(2, 1, 2)));
        h.getLevel().addNewPlayer(player);
        try {
            MeltingTests.melt(h, "minecraft:zombie");
            turn(h, player, "thaumaturge:tainted_goo");
            turn(h, player, "neovitae:raw_crystal_shard");
        } finally {
            player.discard();
        }
        Knowledge.award(player, Set.of(plant("sanguine_lily"), plant("aura_bloom")));
        DEEDS.forEach(deed -> Deeds.done(player, deed));
        for (Item item : BuiltInRegistries.ITEM) {
            ResourceLocation id = BuiltInRegistries.ITEM.getKey(item);
            if (id.getNamespace().equals(Bloodforge.MOD_ID) || id.toString().equals("neovitae:ara_vitae")) show(player, new ItemStack(item));
        }
        if (Feature.SUIT_PLATING.available()) {
            ItemStack plated = new ItemStack(Items.IRON_CHESTPLATE);
            plated.set(SuitPlating.PLATING, Alloy.AURIC_THAUMIUM);
            show(player, plated);
        }
        all.removeIf(name -> player.getAdvancements().getOrStartProgress(manager.get(Bloodforge.id(name))).isDone());
        h.assertTrue(all.isEmpty(), "still open: " + all);
        h.succeed();
    }

    private static void turn(GameTestHelper h, ServerPlayer player, String id) {
        BlockPos soil = new BlockPos(4, 1, 4);
        h.setBlock(soil, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("blightworks:grave_loam")));
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
        BlockPos at = h.absolutePos(soil);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.useItemOn(player, h.getLevel(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
    }

    private static ResourceKey<Plant> plant(String name) {
        return ResourceKey.create(CultivarRegistries.PLANT, Bloodforge.id(name));
    }

    private static void show(ServerPlayer player, ItemStack stack) {
        player.getInventory().setItem(0, stack);
        CriteriaTriggers.INVENTORY_CHANGED.trigger(player, player.getInventory(), stack);
    }
}
