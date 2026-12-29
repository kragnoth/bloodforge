package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.common.datamap.EntitySacrificeHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.titammods.common.blockentities.module.EntityMeltingModule;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.Level;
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
        tests.put("armour_melts_into_no_more", MeltingTests::armour);
        tests.put("melting_pays_the_sacrifice_rate", MeltingTests::meltingPaysTheSacrificeRate);
    }

    /** One second in a real smeltery's melting module. */
    @SuppressWarnings("removal")
    private static FluidStack melt(GameTestHelper h, String id) {
        EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(id));
        LivingEntity mob = (LivingEntity) type.create(h.getLevel(), EntitySpawnReason.COMMAND);
        mob.snapTo(h.absolutePos(BlockPos.ZERO).above(), 0, 0);
        h.getLevel().addFreshEntity(mob);
        FluidTank tank = new FluidTank(100_000);
        var module = module(h, tank);
        float before = mob.getHealth();
        boolean melted = module.interactWithEntities(mob.getBoundingBox());
        h.assertTrue(melted && mob.getHealth() < before, Component.literal(id + " was not hurt"));
        mob.discard();
        return tank.getFluid();
    }

    @SuppressWarnings("removal")
    private static EntityMeltingModule module(GameTestHelper h, FluidTank tank) {
        return new EntityMeltingModule(new EntityMeltingModule.SmelteryParent() {
            public Level getLevel() { return h.getLevel(); }
            public BlockPos getBlockPos() { return h.absolutePos(BlockPos.ZERO); }
            public boolean isFormed() { return true; }
            public boolean hasFuel() { return true; }
        }, tank, stack -> stack);
    }

    /** Melts a mob to the end, or for 300 hits. */
    @SuppressWarnings("removal")
    private static int total(GameTestHelper h, EntityType<? extends Mob> type, Consumer<Mob> dress) {
        Mob mob = type.create(h.getLevel(), EntitySpawnReason.COMMAND);
        mob.snapTo(h.absolutePos(BlockPos.ZERO).above(), 0, 0);
        mob.setNoAi(true);
        h.getLevel().addFreshEntity(mob);
        mob.getAttribute(Attributes.MAX_HEALTH).setBaseValue(20);
        mob.setHealth(20);
        dress.accept(mob);
        mob.tick();
        FluidTank tank = new FluidTank(10_000_000);
        var module = module(h, tank);
        for (int i = 0; i < 300 && mob.isAlive(); i++) {
            mob.invulnerableTime = 0;
            module.interactWithEntities(mob.getBoundingBox());
        }
        mob.discard();
        return tank.getFluidAmount();
    }

    private static void armour(GameTestHelper h) {
        Consumer<Mob> suit = mob -> {
            var protection = h.getLevel().registryAccess().holderOrThrow(Enchantments.FIRE_PROTECTION);
            for (var piece : List.of(Items.NETHERITE_HELMET, Items.NETHERITE_CHESTPLATE, Items.NETHERITE_LEGGINGS, Items.NETHERITE_BOOTS)) {
                ItemStack stack = new ItemStack(piece);
                stack.enchant(protection, 4);
                mob.setItemSlot(mob.getEquipmentSlotForItem(stack), stack);
            }
        };
        Consumer<Mob> resistance = mob -> mob.addEffect(new MobEffectInstance(MobEffects.RESISTANCE, 9999, 4));
        int villager = total(h, EntityType.VILLAGER, mob -> {}), dressed = total(h, EntityType.VILLAGER, suit);
        h.assertTrue(villager == 2000, Component.literal("a villager gives " + villager));
        // a killing blow counts in full, so up to one hit more
        h.assertTrue(dressed > 1500 && dressed <= villager + 200, Component.literal("in netherite it gives " + dressed));
        int horse = total(h, EntityType.HORSE, mob -> {}), armoured = total(h, EntityType.HORSE, mob -> mob.setBodyArmorItem(new ItemStack(Items.NETHERITE_HORSE_ARMOR)));
        h.assertTrue(horse > 0 && armoured > horse / 2 && armoured <= horse + horse / 5, Component.literal("a horse gives " + horse + ", in armour " + armoured));
        h.assertTrue(total(h, EntityType.VILLAGER, resistance) == 0, Component.literal("an unharmed villager pays"));
        h.assertTrue(total(h, EntityType.WOLF, mob -> mob.setBodyArmorItem(new ItemStack(Items.WOLF_ARMOR))) <= total(h, EntityType.WOLF, mob -> {}) + 200, Component.literal("an armoured wolf pays more"));
        h.succeed();
    }

    /** A little less from mobs with armour of their own: the hit takes less health. */
    private static void expect(GameTestHelper h, String mob, String fluid, int amount) {
        FluidStack got = melt(h, mob);
        String name = BuiltInRegistries.FLUID.getKey(got.getFluid()).toString();
        h.assertTrue(name.equals(fluid) && got.getAmount() <= amount && got.getAmount() >= amount * 0.85,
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
