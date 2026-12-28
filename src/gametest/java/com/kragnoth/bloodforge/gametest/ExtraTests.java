package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.metal.Alloy;
import com.kragnoth.bloodforge.metal.Alloys;
import com.kragnoth.bloodforge.metal.SuitPlating;
import com.kragnoth.bloodforge.rite.EmptySuit;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.kragnoth.creativeengineering.content.engine.EngineFuel;
import com.leclowndu93150.thaumaturge.api.aspect.AspectDataMaps;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.warp.WarpLedger;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.api.effect.OpenPipeEffectHandler;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlock;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.material.Fluid;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class ExtraTests {
    private static final BlockPos MIDDLE = new BlockPos(1, 1, 1);

    private ExtraTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("extra_blaze_superheats", ExtraTests::burner);
        tests.put("extra_pipe_purifies", ExtraTests::pipe);
        tests.put("extra_plating_keeps_the_suit", ExtraTests::plating);
        tests.put("extra_data_loads", ExtraTests::data);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static Fluid fluid(String id) {
        return BuiltInRegistries.FLUID.getValue(Identifier.parse(id));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static void burner(GameTestHelper h) {
        h.setBlock(MIDDLE, BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:blaze_burner")).defaultBlockState().setValue(BlazeBurnerBlock.HEAT_LEVEL, BlazeBurnerBlock.HeatLevel.SMOULDERING));
        var tank = h.getLevel().getCapability(Capabilities.Fluid.BLOCK, h.absolutePos(MIDDLE), null);
        try (var tx = Transaction.openRoot()) {
            check(h, tank.insert(FluidResource.of(fluid("hephaestus:molten_blaze")), 1000, tx) == 1000, "burner refused molten blaze");
            tx.commit();
        }
        h.succeedWhen(() -> check(h, h.getBlockState(MIDDLE).getValue(BlazeBurnerBlock.HEAT_LEVEL) == BlazeBurnerBlock.HeatLevel.SEETHING, "not superheated"));
    }

    private static void pipe(GameTestHelper h) {
        ServerPlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "bather"));
        player.snapTo(h.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
        h.getLevel().addNewPlayer(player);
        WarpLedger.change(player, 5, WarpType.TEMPORARY);
        WarpLedger.change(player, 5, WarpType.NORMAL);
        var stack = new FluidStack(fluid("thaumaturge:purifying"), 100);
        long until = h.getTick() + 410;
        h.onEachTick(() -> {
            if (h.getTick() < until) OpenPipeEffectHandler.REGISTRY.get(stack.getFluid()).apply(h.getLevel(), new AABB(h.absolutePos(MIDDLE)), stack);
        });
        h.runAfterDelay(415, () -> {
            var warp = WarpLedger.state(player);
            check(h, warp.get(WarpType.TEMPORARY) == 3 && warp.get(WarpType.NORMAL) == 5, "warp left: " + warp.get(WarpType.TEMPORARY) + " and " + warp.get(WarpType.NORMAL));
            player.discard();
            h.succeed();
        });
    }

    private static void plating(GameTestHelper h) {
        ItemStack suit = new ItemStack(item("creative_arsenal:foundry_plate_chestplate"));
        suit.setDamageValue(7);
        EmptySuit.seat(suit, SpiritusType.INVICTUS);
        for (Alloy alloy : Alloys.ALL.keySet()) {
            var input = new SmithingRecipeInput(new ItemStack(item("hephaestus:plate_cast")), suit, Alloys.ALL.get(alloy).plate().toStack());
            var recipe = h.getLevel().recipeAccess().getRecipeFor(RecipeType.SMITHING, input, h.getLevel());
            check(h, recipe.isPresent(), "no plating with " + alloy.id());
            ItemStack plated = recipe.get().value().assemble(input);
            check(h, plated.is(suit.getItem()) && plated.getDamageValue() == 7 && plated.get(SuitPlating.PLATING) == alloy, "suit changed by " + alloy.id());
            var before = suit.getAttributeModifiers().modifiers();
            var after = plated.getAttributeModifiers().modifiers();
            check(h, after.size() == before.size() + 1 && after.containsAll(before) && after.stream().anyMatch(m -> m.attribute().is(Attributes.MAX_HEALTH)), alloy.id() + " bonus: " + after.size());
            var again = new SmithingRecipeInput(input.template(), plated, input.addition());
            check(h, h.getLevel().recipeAccess().getRecipeFor(RecipeType.SMITHING, again, h.getLevel()).isEmpty(), "plates twice with " + alloy.id());
        }
        h.succeed();
    }

    private static void data(GameTestHelper h) {
        var fuel = EngineFuel.of(new FluidStack(fluid("bloodforge:ichor"), 1));
        check(h, fuel != null && fuel.stress() == 21504, "ichor isn't fuel");
        check(h, h.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse("bloodforge:ichor/distilling"))).isPresent(), "no distilling");
        var pages = h.getLevel().registryAccess().registries().filter(r -> r.key().identifier().getPath().endsWith("research_entry")).findFirst();
        for (Alloy alloy : Alloys.ALL.keySet()) {
            for (var form : new Item[] {Alloys.ALL.get(alloy).ingot().get(), Alloys.ALL.get(alloy).plate().get(), Alloys.ALL.get(alloy).nugget().get(), Alloys.ALL.get(alloy).block().asItem()}) {
                check(h, form.builtInRegistryHolder().getData(AspectDataMaps.BASE_ASPECTS) != null, "no aspects on " + form);
            }
            if (pages.isPresent()) check(h, pages.get().value().containsKey(Identifier.fromNamespaceAndPath("bloodforge", alloy.id())), "no page for " + alloy.id());
        }
        check(h, pages.isPresent(), "no research registry");
        h.succeed();
    }
}
