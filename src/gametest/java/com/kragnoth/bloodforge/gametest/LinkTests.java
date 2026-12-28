package com.kragnoth.bloodforge.gametest;

import com.kragnoth.cultivar.api.CultivarRegistries;
import com.kragnoth.hallmarked.inlay.Inlays;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionStabilitySurvey;
import com.mojang.authlib.GameProfile;
import com.tarbound.network.TarNetwork;
import dev.blightworks.block.loam.LoamConversion;
import dev.blightworks.block.loam.LoamKind;
import dev.blightworks.spawn.SpawnService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class LinkTests {
    private static final BlockPos MIDDLE = new BlockPos(5, 1, 5);

    private LinkTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("link_loams", LinkTests::loams);
        tests.put("link_votive_infusion", LinkTests::votive);
        tests.put("link_data_loads", LinkTests::data);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, message);
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.parse(id));
    }

    private static void block(GameTestHelper h, BlockPos at, String id) {
        h.setBlock(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)));
    }

    private static void loams(GameTestHelper h) {
        for (String[] loam : new String[][] {{"tainted_loam", "thaumaturge:tainted_goo", "thaumaturge"}, {"demon_loam", "neovitae:raw_crystal_shard", "neovitae"}}) {
            block(h, MIDDLE, "bloodforge:" + loam[0]);
            var found = SpawnService.candidates(h.getLevel(), h.absolutePos(MIDDLE), LoamKind.GRAVE).keySet();
            check(h, found.size() == 4 && found.stream().allMatch(type -> EntityType.getKey(type).getNamespace().equals(loam[2])), loam[0] + " raises " + found);
            BlockPos soil = MIDDLE.offset(3, 0, 3);
            block(h, soil, "blightworks:grave_loam");
            BlockPos at = h.absolutePos(soil);
            var farmer = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "farmer"));
            LoamConversion.tryConvert(new ItemStack(item(loam[1])), h.getBlockState(soil), h.getLevel(), at, farmer, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
            check(h, BuiltInRegistries.BLOCK.getKey(h.getBlockState(soil).getBlock()).getPath().equals(loam[0]), loam[0] + " conversion");
        }
        block(h, MIDDLE, "blightworks:grave_loam");
        check(h, SpawnService.candidates(h.getLevel(), h.absolutePos(MIDDLE), LoamKind.GRAVE).keySet().stream().noneMatch(type -> EntityType.getKey(type).getNamespace().equals("neovitae")), "grave loam changed");
        h.succeed();
    }

    private static void votive(GameTestHelper h) {
        block(h, MIDDLE.west(2), "tarbound:votive_skull");
        check(h, InfusionStabilitySurvey.isStabiliser(h.getLevel(), h.absolutePos(MIDDLE.west(2))), "votive skulls don't steady");
        h.setBlock(MIDDLE, Blocks.DIRT);
        check(h, !InfusionStabilitySurvey.isStabiliser(h.getLevel(), h.absolutePos(MIDDLE)), "dirt steadies");
        h.succeed();
    }

    private static void data(GameTestHelper h) {
        var level = h.getLevel();
        for (String alloy : List.of("blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged", "primordial")) {
            check(h, Inlays.STORE.get("bloodforge.inlay." + alloy) != null, alloy + " inlay");
        }
        recipe(h, "links/blood_meal");
        var plants = level.registryAccess().lookupOrThrow(CultivarRegistries.PLANT);
        for (String plant : List.of("sanguine_lily", "aura_bloom")) {
            check(h, plants.get(ResourceKey.create(CultivarRegistries.PLANT, ResourceLocation.parse("bloodforge:" + plant))).isPresent(), plant);
        }
        check(h, level.registryAccess().lookupOrThrow(CultivarRegistries.MUTATION).listElements().filter(cross -> cross.key().location().getNamespace().equals("bloodforge")).count() == 2, "crosses");
        check(h, com.kragnoth.cultivar.content.core.lookup.FertilizerLookup.forItem(level, new ItemStack(item("bloodforge:blood_meal"))).isPresent(), "blood meal");
        for (String filler : List.of("create:limestone", "hephaestus:seared_cobble", "cultivar:seed_meal")) check(h, TarNetwork.seepCost(new ItemStack(item(filler))) > 0, filler + " in the seep");
        check(h, TarNetwork.seepCost(new ItemStack(Items.COBBLESTONE)) == 2, "the seep's own list changed");
        check(h, TarNetwork.seepCost(new ItemStack(item("create:ochrum"))) == 0, "the seep makes ore");
        h.succeed();
    }

    private static void recipe(GameTestHelper h, String name) {
        check(h, h.getLevel().getRecipeManager().byKey(ResourceLocation.parse("bloodforge:" + name)).isPresent(), name + " recipe");
    }
}
