package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.blockentity.AlchemyArrayBlockEntity;
import com.breakinblocks.neovitae.common.blockentity.HellfireForgeBlockEntity;
import com.breakinblocks.neovitae.common.datacomponent.Binding;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.google.gson.JsonParser;
import com.kragnoth.bloodforge.line.Essentia;
import com.leclowndu93150.thaumaturge.api.aspect.AspectCapabilities;
import com.leclowndu93150.thaumaturge.api.aspect.Aspects;
import com.leclowndu93150.thaumaturge.api.aspect.IAspect;
import com.mojang.serialization.JsonOps;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class LineTests {
    private static final BlockPos DEPOT = new BlockPos(0, 1, 0);

    private LineTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("line_runs_every_step", LineTests::everyStep);
        tests.put("line_waits_for_blood", LineTests::waitsForBlood);
        tests.put("line_takes_all_or_nothing", LineTests::allOrNothing);
        tests.put("line_refuses_bad_prices", LineTests::badPrices);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private static DepotBlockEntity depot(GameTestHelper h, BlockPos at, Item item) {
        h.setBlock(at, block("create:depot"));
        var depot = h.getBlockEntity(at, DepotBlockEntity.class);
        depot.setHeldItem(new ItemStack(item));
        return depot;
    }

    private static UUID circle(GameTestHelper h, BlockPos depot, int blood) {
        UUID owner = UUID.randomUUID();
        AnimaHelper.getAnima(owner).add(AnimaTicket.create(blood), 1_000_000);
        h.setBlock(depot.above(), block("neovitae:alchemy_array"));
        h.getBlockEntity(depot.above(), AlchemyArrayBlockEntity.class).setOwnerBinding(new Binding(owner, "tester"));
        return owner;
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static void everyStep(GameTestHelper h) {
        BlockPos second = DEPOT.offset(3, 0, 0), third = DEPOT.offset(6, 0, 0);
        var first = depot(h, DEPOT, Items.STICK);
        UUID owner = circle(h, DEPOT, 1500);

        h.setBlock(second.above(2), block("neovitae:hellfire_forge"));
        var forge = h.getBlockEntity(second.above(2), HellfireForgeBlockEntity.class);
        ItemStack gem = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("neovitae:spiritus_gem_petty")));
        SpiritusHelper.fillSpiritus(gem, SpiritusType.RAW, 50, true);
        double filled = SpiritusHelper.getSpiritus(gem, SpiritusType.RAW);
        forge.inv.setStackInSlot(HellfireForgeBlockEntity.GEM_SLOT, gem);
        var gate = depot(h, second, Items.AIR);

        var last = depot(h, third, Items.AIR);
        h.setBlock(third.north(), block("thaumaturge:pedestal_arcane"));
        int x = 0;
        for (String name : new String[]{"lux", "tenebrae"}) {
            BlockPos at = third.offset(x++, 2, 2);
            h.setBlock(at, block("thaumaturge:jar_normal"));
            var aspect = Aspects.resolve(h.getLevel(), ResourceKey.create(IAspect.REGISTRY_KEY, Identifier.fromNamespaceAndPath("thaumaturge", name)));
            int left = h.getLevel().getCapability(AspectCapabilities.CONTAINER, h.absolutePos(at), null).fill(aspect, 10);
            check(h, left == 0, "jar didn't take " + name);
        }

        int[] at = {0};
        h.succeedWhen(() -> {
            if (at[0] == 0) {
                check(h, first.getHeldItem().is(Items.BLAZE_ROD), "circle: " + first.getHeldItem());
                check(h, AnimaHelper.getAnima(owner).getCurrentEV() == 500, "blood left: " + AnimaHelper.getAnima(owner).getCurrentEV());
                gate.setHeldItem(first.getHeldItem().copy());
                at[0]++;
            }
            if (at[0] == 1) {
                double left = SpiritusHelper.getSpiritus(forge.inv.getStackInSlot(HellfireForgeBlockEntity.GEM_SLOT), SpiritusType.RAW);
                check(h, left < filled, "gate hasn't fired, gem holds " + left);
                check(h, Math.abs(filled - left - 20) < 0.01, "Spiritus used: " + (filled - left));
                last.setHeldItem(gate.getHeldItem().copy());
                at[0]++;
            }
            check(h, last.getHeldItem().is(Items.DIAMOND), "pedestal: " + last.getHeldItem());
        });
    }

    /** Too little essentia: nothing is taken. The idle circle above the depot doesn't get in the pedestal's way. */
    private static void allOrNothing(GameTestHelper h) {
        var depot = depot(h, DEPOT, Items.COPPER_INGOT);
        circle(h, DEPOT, 1000);
        h.setBlock(DEPOT.north(), block("thaumaturge:pedestal_arcane"));
        BlockPos at = DEPOT.offset(2, 0, 2);
        h.setBlock(at, block("thaumaturge:jar_normal"));
        var lux = Essentia.aspect(h.getLevel(), Identifier.fromNamespaceAndPath("thaumaturge", "lux"));
        var jar = h.getLevel().getCapability(AspectCapabilities.CONTAINER, h.absolutePos(at), null);
        jar.fill(lux, 3);
        h.runAfterDelay(90, () -> {
            check(h, depot.getHeldItem().is(Items.COPPER_INGOT), "worked without enough essentia");
            check(h, jar.amountOf(lux) == 3, "took essentia for nothing");
            jar.fill(lux, 2);
        });
        h.runAfterDelay(91, () -> h.succeedWhen(() -> {
            check(h, depot.getHeldItem().is(Items.APPLE), "still waiting");
            check(h, jar.amountOf(lux) == 1, "wrong price, left: " + jar.amountOf(lux));
        }));
    }

    private static void badPrices(GameTestHelper h) {
        var ops = h.getLevel().registryAccess().createSerializationContext(JsonOps.INSTANCE);
        String[] bad = {"chalk_circle:neovitae:raw", "hellfire_gate:neovitae:rwa"};
        for (String entry : bad) {
            String[] part = entry.split(":", 2);
            var json = JsonParser.parseString("{\"type\":\"bloodforge:" + part[0] + "\",\"ingredients\":[\"minecraft:stick\"],\"results\":[{\"id\":\"minecraft:stick\"}],\"price\":{\"" + part[1] + "\":5}}");
            check(h, Recipe.CODEC.parse(ops, json).error().isPresent(), entry + " was accepted");
        }
        h.succeed();
    }

    private static void waitsForBlood(GameTestHelper h) {
        var depot = depot(h, DEPOT, Items.GOLD_INGOT);
        UUID owner = circle(h, DEPOT, 50);
        h.runAfterDelay(80, () -> {
            check(h, depot.getHeldItem().is(Items.GOLD_INGOT), "worked without enough blood");
            AnimaHelper.getAnima(owner).add(AnimaTicket.create(60), 1_000_000);
        });
        h.runAfterDelay(81, () -> h.succeedWhen(() -> {
            check(h, depot.getHeldItem().is(Items.EMERALD), "still waiting");
            check(h, AnimaHelper.getAnima(owner).getCurrentEV() == 10, "wrong price");
        }));
    }
}
