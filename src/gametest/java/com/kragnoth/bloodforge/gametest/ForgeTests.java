package com.kragnoth.bloodforge.gametest;

import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.stal111.forbidden_arcanus.common.block.entity.forge.HephaestusForgeBlockEntity;
import com.stal111.forbidden_arcanus.common.block.entity.forge.essence.EssenceType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.Map;
import java.util.function.Consumer;

/** Forbidden & Arcanus's forge over a depot. */
final class ForgeTests {
    private static final BlockPos DEPOT = new BlockPos(5, 1, 5);

    private ForgeTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("line_hephaestus_forge", ForgeTests::forge);
    }

    private static void set(GameTestHelper h, BlockPos at, String id) {
        h.setBlock(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse(id)));
    }

    private static HephaestusForgeBlockEntity filled(GameTestHelper h, int tier) {
        set(h, DEPOT.above(2), "forbidden_arcanus:hephaestus_forge_tier_" + tier);
        var forge = h.<HephaestusForgeBlockEntity>getBlockEntity(DEPOT.above(2));
        forge.getEssenceManager().increaseEssence(EssenceType.AUREAL, 9);
        forge.getEssenceManager().increaseEssence(EssenceType.SOULS, 3);
        return forge;
    }

    /** Waits for the second tier, then for the second pedestal. */
    private static void forge(GameTestHelper h) {
        set(h, DEPOT, "create:depot");
        var depot = h.<DepotBlockEntity>getBlockEntity(DEPOT);
        depot.setHeldItem(new ItemStack(Items.BRICK));
        set(h, DEPOT.east(2), "forbidden_arcanus:darkstone_pedestal");
        set(h, DEPOT.west(2), "forbidden_arcanus:darkstone_pedestal");
        filled(h, 1);
        HephaestusForgeBlockEntity[] forge = {null};
        int[] had = new int[2];
        h.runAfterDelay(80, () -> {
            h.assertTrue(depot.getHeldItem().is(Items.BRICK), "worked in a forge of the first tier");
            h.setBlock(DEPOT.west(2), net.minecraft.world.level.block.Blocks.AIR);
            forge[0] = filled(h, 2);  // an upgraded forge keeps what it held
            had[0] = forge[0].getEssenceManager().getEssence(EssenceType.AUREAL);
            had[1] = forge[0].getEssenceManager().getEssence(EssenceType.SOULS);
        });
        h.runAfterDelay(160, () -> {
            h.assertTrue(depot.getHeldItem().is(Items.BRICK), "worked with one pedestal");
            set(h, DEPOT.west(2), "forbidden_arcanus:darkstone_pedestal");
        });
        h.runAfterDelay(161, () -> h.succeedWhen(() -> {
            var left = forge[0].getEssenceManager();
            h.assertTrue(depot.getHeldItem().is(Items.NETHER_BRICK), "still waiting");
            h.assertTrue(left.getEssence(EssenceType.AUREAL) == had[0] - 5 && left.getEssence(EssenceType.SOULS) == had[1] - 2, "left " + left.getEssence(EssenceType.AUREAL) + " aureal and " + left.getEssence(EssenceType.SOULS) + " souls, had " + had[0] + " and " + had[1]);
        }));
    }
}
