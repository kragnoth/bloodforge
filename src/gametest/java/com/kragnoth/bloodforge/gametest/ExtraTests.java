package com.kragnoth.bloodforge.gametest;

import net.minecraft.world.level.block.Blocks;
import java.util.List;
import com.simibubi.create.content.processing.basin.BasinRecipe;
import com.simibubi.create.content.processing.basin.BasinBlockEntity;
import com.simibubi.create.content.kinetics.mixer.CompactingRecipe;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import com.simibubi.create.foundation.utility.BlockHelper;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.common.damagesource.DamageContainer;
import net.neoforged.neoforge.common.NeoForge;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.tags.TagKey;
import com.kragnoth.creativearsenal.registry.ModArsenal;
import com.kragnoth.creativearsenal.content.arsenal.GunItem;
import com.kragnoth.creativearsenal.content.arsenal.BulletEntity;
import com.kragnoth.bloodforge.metal.AlloyRounds;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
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
        tests.put("extra_rounds_keep_their_alloy", ExtraTests::rounds);
        tests.put("extra_rounds_are_pressed", ExtraTests::pressRounds);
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
        var level = h.getLevel();
        var burner = level.getBlockEntity(h.absolutePos(MIDDLE));
        BlockPos copy = MIDDLE.above(2);
        BlockHelper.placeSchematicBlock(level, h.getBlockState(MIDDLE), h.absolutePos(copy), ItemStack.EMPTY, BlockHelper.prepareBlockEntityData(level, h.getBlockState(MIDDLE), burner));
        check(h, level.getCapability(Capabilities.Fluid.BLOCK, h.absolutePos(copy), null).getAmountAsLong(0) == 0, "a schematic copied the fuel");
        burner.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), burner.saveWithFullMetadata(level.registryAccess())));
        check(h, tank.getAmountAsLong(0) == 1000, "fuel lost on reload");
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
            check(h, warp.get(WarpType.TEMPORARY) == 2 && warp.get(WarpType.NORMAL) == 5, "warp left: " + warp.get(WarpType.TEMPORARY) + " and " + warp.get(WarpType.NORMAL));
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
            check(h, plated.is(suit.getItem()) && plated.getDamageValue() == suit.getDamageValue() && plated.get(SuitPlating.PLATING) == alloy, "suit changed by " + alloy.id() + " with " + recipe.get().id());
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

    private static void rounds(GameTestHelper h) {
        var level = h.getLevel();
        ServerPlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "gunner"));
        player.snapTo(h.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
        level.addNewPlayer(player);
        player.setHealth(player.getMaxHealth() / 2);
        check(h, Math.abs(hurt(h, player, "creative_arsenal:rifle_round", "minecraft:iron_golem") - 10) < 0.01, "a plain round changed");
        check(h, Math.abs(hurt(h, player, "bloodforge:blood_steel_rifle_round", "minecraft:iron_golem") - 11.75F) < 0.01, "blood steel");
        check(h, Math.abs(hurt(h, player, "bloodforge:auric_thaumium_rifle_round", "minecraft:iron_golem") - 10) < 0.01, "auric on a golem");
        check(h, Math.abs(hurt(h, player, "bloodforge:auric_thaumium_rifle_round", "thaumaturge:eldritch_guardian") - 13) < 0.01, "auric on a guardian");
        int before = AnimaHelper.getAnima(player).getCurrentEV();
        hurt(h, player, "bloodforge:sanguine_thaumium_rifle_round", "minecraft:iron_golem");
        int paid = AnimaHelper.getAnima(player).getCurrentEV() - before;
        check(h, paid == 150, "blood paid: " + paid);
        hurt(h, player, "bloodforge:sanguine_thaumium_rifle_round", "minecraft:chicken");
        paid = AnimaHelper.getAnima(player).getCurrentEV() - before - paid;
        check(h, paid == 60, "blood paid for a chicken: " + paid);
        Item plain = item("creative_arsenal:rifle_round"), tipped = item("bloodforge:voidforged_rifle_round");
        check(h, AlloyRounds.choose(tipped, plain, false) == null && AlloyRounds.choose(plain, tipped, false) == null, "a loaded gun mixed its tips");
        check(h, AlloyRounds.choose(tipped, plain, true) == tipped && AlloyRounds.choose(tipped, tipped, false) == tipped, "the gun refused its round");
        hurt(h, player, "bloodforge:voidforged_rifle_round", "minecraft:chicken");
        check(h, level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6)).stream().anyMatch(drop -> drop.getItem().is(item("neovitae:raw_spiritus"))), "no Spiritus");
        for (String caliber : AlloyRounds.CALIBERS) {
            var ammo = TagKey.create(Registries.ITEM, Identifier.parse("creative_arsenal:ammo/" + caliber));
            check(h, new ItemStack(item("bloodforge:voidforged_" + caliber)).is(ammo) && new ItemStack(item("creative_arsenal:" + caliber)).is(ammo), caliber + " tag");
            check(h, level.recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse("bloodforge:alloy_rounds/voidforged_" + caliber))).isPresent(), caliber + " recipe");
        }
        player.discard();
        h.succeed();
    }

    /** Plain rounds and a nugget in a basin fit one pressing recipe each, and make as many rounds as went in. */
    private static void pressRounds(GameTestHelper h) {
        var level = h.getLevel();
        var counts = Map.of("pistol_round", 4, "magnum_round", 2, "rifle_round", 3, "heavy_round", 2);
        var pressing = level.recipeAccess().getRecipes().stream().filter(recipe -> recipe.value() instanceof CompactingRecipe).toList();
        for (String alloy : List.of("blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged")) {
            counts.forEach((caliber, count) -> {
                h.setBlock(MIDDLE, Blocks.AIR);
                h.setBlock(MIDDLE, BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:basin")));
                var basin = h.getBlockEntity(MIDDLE, BasinBlockEntity.class);
                basin.getInputInventory().setStackInSlot(0, new ItemStack(item("creative_arsenal:" + caliber), count));
                basin.getInputInventory().setStackInSlot(1, new ItemStack(item("bloodforge:" + alloy + "_nugget")));
                String round = "bloodforge:" + alloy + "_" + caliber;
                var fits = pressing.stream().filter(recipe -> BasinRecipe.match(basin, recipe.value())).toList();
                check(h, fits.size() == 1 && BasinRecipe.apply(basin, fits.getFirst().value()), round + " fits " + fits.stream().map(recipe -> recipe.id().identifier()).toList());
                ItemStack made = basin.getOutputInventory().getStackInSlot(0);
                check(h, made.is(item(round)) && made.getCount() == count && basin.getInputInventory().getStackInSlot(0).isEmpty() && basin.getInputInventory().getStackInSlot(1).isEmpty(), round + " made " + made);
            });
        }
        h.succeed();
    }

    /** Fires a real gun with that round, then lands its bullet for 10 and says what reached the target before armour. */
    private static float hurt(GameTestHelper h, ServerPlayer player, String round, String target) {
        var level = h.getLevel();
        ItemStack gun = BuiltInRegistries.ITEM.stream().filter(GunItem.class::isInstance).map(ItemStack::new)
                .filter(stack -> GunItem.stats(stack).ammo().get() == item("creative_arsenal:rifle_round")).findFirst().orElseThrow();
        gun.set(ModArsenal.AMMO_TYPE.get(), item(round));
        GunItem.setLoaded(gun, 1);
        check(h, GunItem.fire(level, player, gun), "the gun didn't fire");
        var bullet = level.getEntitiesOfClass(BulletEntity.class, player.getBoundingBox().inflate(4)).getFirst();
        var victim = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.parse(target)).create(level, EntitySpawnReason.COMMAND);
        victim.snapTo(player.position().add(1, 0, 0));
        level.addFreshEntity(victim);
        var event = new LivingIncomingDamageEvent(victim, new DamageContainer(bullet.source(victim), 10));
        NeoForge.EVENT_BUS.post(event);
        victim.hurtServer(level, bullet.source(victim), 10);
        bullet.discard();
        victim.discard();
        return event.getAmount();
    }
}
