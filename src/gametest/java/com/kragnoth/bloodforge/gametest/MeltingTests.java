package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.common.datamap.EntitySacrificeHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.titammods.block.module.EntityMeltingModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

final class MeltingTests {
    private static final String BLOOD = "neovitae:essentia_vitae_source";

    private MeltingTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("mobs_melt_into_blood", MeltingTests::mobsMeltIntoBlood);
        tests.put("exceptions_keep_their_fluid", MeltingTests::exceptionsKeepTheirFluid);
        tests.put("melting_pays_the_sacrifice_rate", MeltingTests::meltingPaysTheSacrificeRate);
    }

    /** One second in a real smeltery's melting module. */
    @SuppressWarnings("removal")
    private static FluidStack melt(GameTestHelper h, String id) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(id));
        LivingEntity mob = (LivingEntity) type.create(h.getLevel());
        mob.moveTo(h.absolutePos(BlockPos.ZERO).above(), 0, 0);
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
        h.assertTrue(melted && mob.getHealth() < before, id + " was not hurt");
        mob.discard();
        return tank.getFluid();
    }

    private static void expect(GameTestHelper h, String mob, String fluid, int amount) {
        FluidStack got = melt(h, mob);
        String name = BuiltInRegistries.FLUID.getKey(got.getFluid()).toString();
        h.assertTrue(name.equals(fluid) && got.getAmount() == amount, mob + " gave " + got.getAmount() + " " + name + ", wanted " + amount + " " + fluid);
    }

    private static void mobsMeltIntoBlood(GameTestHelper h) {
        expect(h, "minecraft:zombie", BLOOD, 100);
        expect(h, "minecraft:cow", BLOOD, 50);
        expect(h, "minecraft:villager", BLOOD, 200);
        expect(h, "minecraft:zombified_piglin", BLOOD, 150);
        if (ModList.get().isLoaded("thaumaturge")) expect(h, "thaumaturge:pech", BLOOD, 150);
        h.succeed();
    }

    private static void exceptionsKeepTheirFluid(GameTestHelper h) {
        expect(h, "minecraft:blaze", "hephaestus:molten_blaze", 90);
        expect(h, "minecraft:magma_cube", "minecraft:lava", 45);
        for (String boss : List.of("minecraft:wither", "minecraft:warden")) {
            var got = melt(h, boss);
            h.assertTrue(!BuiltInRegistries.FLUID.getKey(got.getFluid()).toString().equals(BLOOD), boss + " gave blood");
        }
        h.succeed();
    }

    private static void meltingPaysTheSacrificeRate(GameTestHelper h) {
        int checked = 0;
        for (var holder : h.getLevel().getServer().getRecipeManager().getAllRecipesFor(com.titammods.setup.ModRecipes.ENTITY_MELTING_TYPE.get())) {
            if (!holder.id().getNamespace().equals(Bloodforge.MOD_ID)) continue;
            var recipe = holder.value();
            int rate = EntitySacrificeHelper.calculateEV(recipe.entityType(), 1);
            h.assertTrue(recipe.output().getAmount() == rate * recipe.damage(), holder.id() + " pays " + recipe.output().getAmount() + " for " + recipe.damage() + " damage at rate " + rate);
            checked++;
        }
        int wanted = ModList.get().isLoaded("thaumaturge") ? 93 : 75;
        h.assertTrue(checked == wanted, "expected " + wanted + " recipes, found " + checked);
        h.succeed();
    }
}
