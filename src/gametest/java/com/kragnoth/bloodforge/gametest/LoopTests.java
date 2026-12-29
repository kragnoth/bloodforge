package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.lineshaft.feature.castingvat.CastingData;
import com.leclowndu93150.thaumaturge.api.aspect.AspectIndexAccess;
import com.leclowndu93150.thaumaturge.api.aspect.AspectInstance;
import com.leclowndu93150.thaumaturge.content.recipe.crucible.CrucibleRecipe;
import com.mojang.authlib.GameProfile;
import com.titammods.hephaestus_tools.materials.MaterialId;
import com.titammods.hephaestus_tools.table.ToolMastery;
import com.titammods.hephaestus_tools.table.ToolXp;
import com.titammods.hephaestus_tools.tools.modifier.ModifierEffects;
import com.titammods.hephaestus_tools.tools.nbt.ToolConstructionData;
import com.titammods.hephaestus_tools.tools.nbt.ToolStack;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Recipes and perks that paid out more than they cost. */
final class LoopTests {
    private LoopTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("hammer_silk_no_bonus", LoopTests::silk);
        tests.put("gear_melts_to_its_cost", LoopTests::gear);
        tests.put("crucible_costs_more_than_it_gives", LoopTests::crucible);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    /** Digs a vein of 27 with the Motherlode mastery. What drops: ore blocks and diamonds. */
    private static int[] vein(GameTestHelper h, boolean silkTouch) {
        BlockPos.betweenClosed(3, 1, 3, 5, 3, 5).forEach(pos -> h.setBlock(pos, Blocks.DIAMOND_ORE));
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "miner"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        BlockPos at = h.absolutePos(new BlockPos(4, 3, 4));
        player.snapTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 90);
        MaterialId netherite = MaterialId.of("hephaestus_tools", "netherite");
        ItemStack tool = ToolStack.createTool(new ItemStack(item("hephaestus_tools:vein_hammer")), List.of(netherite, netherite, netherite, netherite));
        ToolXp.addXp(tool, player, 1000000);
        ToolMastery.choose(tool, 2);
        if (silkTouch) {
            ToolStack.addModifier(tool, new ToolConstructionData.ModifierEntry(ModifierEffects.SILK_TOUCH, 1));
            ToolStack.recalculate(tool);
        }
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.gameMode.destroyBlock(at);
        int[] found = new int[2];
        for (ItemEntity drop : h.getLevel().getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(8))) {
            if (drop.getItem().is(Items.DIAMOND_ORE)) found[0] += drop.getItem().getCount();
            if (drop.getItem().is(Items.DIAMOND)) found[1] += drop.getItem().getCount();
            drop.discard();
        }
        return found;
    }

    private static void silk(GameTestHelper h) {
        int[] plain = vein(h, false), silk = vein(h, true);
        check(h, plain[0] == 0 && plain[1] > 27, "the mastery gives no bonus without Silk Touch: " + plain[1]);
        check(h, silk[0] == 27 && silk[1] == 0, "with Silk Touch: " + silk[0] + " ore and " + silk[1] + " diamonds");
        Feature.VEIN_BONUS.set(false);
        try {
            check(h, vein(h, true)[1] > 0, "the switch does nothing");
        } finally {
            Feature.VEIN_BONUS.set(true);
        }
        h.succeed();
    }

    private static void gear(GameTestHelper h) {
        CastingData vat = CastingData.server(h.getLevel().getServer());
        var gear = vat.melt(new ItemStack(item("creativeengineering:steel_gear")));
        var ingot = vat.melt(new ItemStack(item("creativeengineering:steel_ingot")));
        check(h, gear != null && ingot != null, "steel doesn't melt");
        check(h, gear.metal().equals("steel") && gear.amount() == ingot.amount(), "a gear melts into " + gear.amount() + " " + gear.metal());
        h.succeed();
    }

    private static void crucible(GameTestHelper h) {
        // what one more of each is worth at most: an ingot's ninth, or the dyes milled from a sac
        gains(h, "iron_nugget_transmutation", Items.IRON_NUGGET, Items.IRON_INGOT, 1 / 9.0);
        gains(h, "gold_nugget_transmutation", Items.GOLD_NUGGET, Items.GOLD_INGOT, 1 / 9.0);
        gains(h, "dye", Items.INK_SAC, Items.BLACK_DYE, 2);
        h.succeed();
    }

    private static void gains(GameTestHelper h, String name, Item made, Item better, double each) {
        var key = ResourceKey.create(Registries.RECIPE, Identifier.fromNamespaceAndPath("thaumaturge", "crucible/" + name));
        var recipe = (CrucibleRecipe) h.getLevel().getServer().getRecipeManager().byKey(key).orElseThrow().value();
        int more = recipe.rawResult().count() - 1;
        check(h, recipe.rawResult().item().value() == made && more > 0, name + " makes something else");
        boolean loses = false;
        for (AspectInstance paid : recipe.aspects().entries()) {
            double back = Math.max(AspectIndexAccess.of(made).amountOf(paid.aspect()), AspectIndexAccess.of(better).amountOf(paid.aspect()) * each) * more;
            loses |= back < paid.amount();
        }
        check(h, loses, name + " pays for itself");
    }
}
