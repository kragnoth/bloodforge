package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.titammods.hephaestus_tools.effect.HitDetails;
import com.titammods.hephaestus_tools.effect.ToolEffects;
import com.titammods.hephaestus_tools.materials.trait.ToolTraits;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.Vec3;
import java.util.ArrayList;
import java.util.Collections;
import com.titammods.hephaestus_tools.tools.nbt.ToolStack;
import com.titammods.hephaestus_tools.tools.helper.ToolBuildHandler;
import com.kragnoth.bloodforge.metal.Alloy;
import com.kragnoth.bloodforge.metal.Alloys;
import com.mojang.authlib.GameProfile;
import com.titammods.hephaestus_armory.material.ArmorMaterials;
import com.titammods.hephaestus_tools.materials.MaterialId;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class AlloyTests {
    private AlloyTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("alloys_tithe", AlloyTests::tithe);
        tests.put("alloys_load", AlloyTests::load);
        tests.put("alloy_traits", AlloyTests::traits);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, message);
    }

    private static void load(GameTestHelper h) {
        check(h, Alloys.ALL.size() == Alloy.values().length, "alloys missing");
        var recipes = h.getLevel().getServer().getRecipeManager().getRecipes();
        for (Alloy alloy : Alloy.values()) {
            long made = recipes.stream().filter(r -> r.id().getNamespace().equals("bloodforge")
                    && r.id().getPath().startsWith("alloys/") && r.id().getPath().contains(alloy.id())).count();
            check(h, made >= 1 + 8 + 32 + 2 + 1, alloy.id() + " has only " + made + " recipes");
            check(h, BuiltInRegistries.FLUID.containsKey(ResourceLocation.parse("bloodforge:molten_" + alloy.id())), alloy.id() + " fluid");
            MaterialId metal = MaterialId.of("hephaestus_tools", alloy.id());
            check(h, ArmorMaterials.all().containsKey(metal), alloy.id() + " makes no armour");
            check(h, !ToolTraits.ofSlot(metal, 0).isEmpty(), alloy.id() + " has no tool traits");
        }
        h.succeed();
    }

    /** A hit pays the wielder's own network, and never for more than the target could lose. */
    private static void tithe(GameTestHelper h) {
        var level = h.getLevel();
        var player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "tither"));
        player.moveTo(h.absoluteVec(new Vec3(1, 1, 1)));
        level.addNewPlayer(player);
        var chicken = h.spawnWithNoFreeWill(EntityType.CHICKEN, new BlockPos(1, 1, 2));
        var sword = gear("hephaestus_tools:sword", "sanguine_thaumium");
        int[] paid = new int[2];
        float[] hits = {2, 100};
        for (int i = 0; i < 2; i++) {
            int before = AnimaHelper.getAnima(player).getCurrentEV();
            ToolEffects.afterHit(player, chicken, sword, new HitDetails(hits[i], false, 1));
            paid[i] = AnimaHelper.getAnima(player).getCurrentEV() - before;
        }
        player.discard();
        check(h, paid[0] > 0 && paid[1] == paid[0] * chicken.getMaxHealth() / 2, "tithed " + paid[0] + " and " + paid[1]);
        h.succeed();
    }

    private static ItemStack gear(String id, String metal) {
        return ToolBuildHandler.buildSingleMaterial(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)), MaterialId.of("hephaestus_tools", metal));
    }

    private static ItemStack armor(String metal) {
        ItemStack stack = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse("hephaestus_armory:plate_chestplate")));
        int parts = ToolBuildHandler.getPartCount(stack.getItem());
        ToolStack.setMaterials(stack, Collections.nCopies(Math.max(1, parts), MaterialId.of("hephaestus_tools", metal)));
        return stack;
    }

    private static void traits(GameTestHelper h) {
        var player = h.makeMockPlayer(GameType.SURVIVAL);
        player.moveTo(h.absoluteVec(new Vec3(1, 1, 1)));
        var zombie = h.spawnWithNoFreeWill(EntityType.ZOMBIE, new BlockPos(1, 1, 2));
        var sword = gear("hephaestus_tools:sword", "blood_steel");
        float rested = ToolEffects.modifyDamage(player, zombie, sword, 10);
        player.setHealth(player.getMaxHealth() / 4);
        float hurt = ToolEffects.modifyDamage(player, zombie, sword, 10);
        check(h, Math.abs(hurt - rested - 3) < 0.01, "frenzy adds " + (hurt - rested));

        var drops = new ArrayList<ItemEntity>();
        ToolEffects.modifyKillDrops(player, zombie, gear("hephaestus_tools:sword", "voidforged"), drops);
        check(h, drops.size() == 1 && SpiritusHelper.getSpiritus(drops.getFirst().getItem(), SpiritusType.RAW) == Math.round(zombie.getMaxHealth() * 1.5) / 10.0, "reaping drops " + drops);

        var chest = armor("sanguine_thaumium");
        double[] saved = {0};
        chest.getAttributeModifiers().forEach(EquipmentSlot.CHEST, (attribute, modifier) -> {
            if (attribute.is(ResourceLocation.parse("neovitae:sigil_cost_reduction"))) saved[0] += modifier.amount();
        });
        check(h, saved[0] == 5, "communion saves " + saved[0]);
        h.succeed();
    }
}
