package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.common.datamap.EntitySacrificeHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.titammods.common.blockentities.module.EntityMeltingModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@EventBusSubscriber(modid = Bloodforge.MOD_ID)
public final class BloodforgeTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();
    private static final String BLOOD = "neovitae:essentia_vitae_source";

    static {
        TESTS.put("mobs_melt_into_blood", BloodforgeTests::mobsMeltIntoBlood);
        TESTS.put("exceptions_keep_their_fluid", BloodforgeTests::exceptionsKeepTheirFluid);
        TESTS.put("melting_pays_the_sacrifice_rate", BloodforgeTests::meltingPaysTheSacrificeRate);
        GolemFarmingTests.add(TESTS);
        LineTests.add(TESTS);
        AlloyTests.add(TESTS);
    }

    @SubscribeEvent
    static void functions(RegisterEvent event) {
        TESTS.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, Bloodforge.id(name), () -> test));
    }

    @SubscribeEvent
    static void tests(RegisterGameTestsEvent event) {
        var env = event.registerEnvironment(Bloodforge.id("default"), new TestEnvironmentDefinition.AllOf(List.of()));
        TESTS.keySet().forEach(name -> event.registerTest(Bloodforge.id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, Bloodforge.id(name)),
                new TestData<>(env, name.startsWith("golem_") || name.startsWith("line_") ? Bloodforge.id("field") : Identifier.withDefaultNamespace("empty"), 1200, 0, true))));
    }

    /** One second in a real smeltery's melting module. */
    @SuppressWarnings("removal")
    private static FluidStack melt(GameTestHelper h, String id) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
        LivingEntity mob = (LivingEntity) type.create(h.getLevel(), EntitySpawnReason.COMMAND);
        mob.snapTo(h.absolutePos(BlockPos.ZERO).above(), 0, 0);
        h.getLevel().addFreshEntity(mob);
        FluidTank tank = new FluidTank(100_000);
        var module = new EntityMeltingModule(new EntityMeltingModule.SmelteryParent() {
            public Level getLevel() { return h.getLevel(); }
            public BlockPos getBlockPos() { return h.absolutePos(BlockPos.ZERO); }
            public boolean isFormed() { return true; }
            public boolean hasFuel() { return true; }
        }, tank, stack -> stack);
        float before = mob.getHealth();
        boolean melted = module.interactWithEntities(mob.getBoundingBox());
        h.assertTrue(melted && mob.getHealth() < before, Component.literal(id + " was not hurt"));
        mob.discard();
        return tank.getFluid();
    }

    private static void expect(GameTestHelper h, String mob, String fluid, int amount) {
        FluidStack got = melt(h, mob);
        String name = BuiltInRegistries.FLUID.getKey(got.getFluid()).toString();
        h.assertTrue(name.equals(fluid) && got.getAmount() == amount,
                Component.literal(mob + " gave " + got.getAmount() + " " + name + ", wanted " + amount + " " + fluid));
    }

    private static void mobsMeltIntoBlood(GameTestHelper h) {
        expect(h, "minecraft:zombie", BLOOD, 100);
        expect(h, "minecraft:cow", BLOOD, 50);
        expect(h, "minecraft:villager", BLOOD, 200);
        expect(h, "minecraft:zombified_piglin", BLOOD, 150);
        expect(h, "thaumaturge:pech", BLOOD, 150);
        h.succeed();
    }

    private static void exceptionsKeepTheirFluid(GameTestHelper h) {
        expect(h, "minecraft:blaze", "hephaestus:molten_blaze", 90);
        expect(h, "minecraft:magma_cube", "minecraft:lava", 45);
        for (String boss : List.of("minecraft:wither", "minecraft:warden")) {
            var got = melt(h, boss);
            h.assertTrue(!BuiltInRegistries.FLUID.getKey(got.getFluid()).toString().equals(BLOOD), Component.literal(boss + " gave blood"));
        }
        h.succeed();
    }

    private static void meltingPaysTheSacrificeRate(GameTestHelper h) {
        int checked = 0;
        for (var holder : h.getLevel().getServer().getRecipeManager().recipeMap().byType(com.titammods.setup.ModRecipes.ENTITY_MELTING_TYPE.get())) {
            if (!holder.id().identifier().getNamespace().equals(Bloodforge.MOD_ID)) continue;
            var recipe = holder.value();
            int rate = EntitySacrificeHelper.calculateEV(recipe.entityType(), 1);
            h.assertTrue(recipe.resultAmount() == rate * recipe.damage(),
                    Component.literal(holder.id().identifier() + " pays " + recipe.resultAmount() + " for " + recipe.damage() + " damage at rate " + rate));
            checked++;
        }
        h.assertTrue(checked == 93, Component.literal("expected 93 recipes, found " + checked));
        h.succeed();
    }
}
