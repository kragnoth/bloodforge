package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.metal.Umbrellas;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.ItemTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class UmbrellaTests {
    /** What WrenchChecksMixin patches: loading them fails if Create drops one of these checks. */
    private static final List<String> PATCHED = List.of(
            "com.simibubi.create.content.contraptions.AbstractContraptionEntity",
            "com.simibubi.create.content.contraptions.actors.trainControls.ControlsInteractionBehaviour",
            "com.simibubi.create.content.contraptions.elevator.ElevatorContactBlock",
            "com.simibubi.create.content.contraptions.glue.SuperGlueHandler",
            "com.simibubi.create.content.contraptions.minecart.MinecartCouplingItem",
            "com.simibubi.create.content.contraptions.minecart.MinecartEvents",
            "com.simibubi.create.content.contraptions.mounted.MinecartContraptionItem",
            "com.simibubi.create.content.contraptions.wrench.RadialWrenchMenuSubmitPacket",
            "com.simibubi.create.content.decoration.girder.GirderBlock",
            "com.simibubi.create.content.equipment.blueprint.BlueprintEntity",
            "com.simibubi.create.content.equipment.wrench.WrenchEventHandler",
            "com.simibubi.create.content.kinetics.crafter.MechanicalCrafterBlock",
            "com.simibubi.create.content.kinetics.crank.ValveHandleBlock",
            "com.simibubi.create.content.kinetics.deployer.DeployerBlock",
            "com.simibubi.create.content.kinetics.deployer.DeployerMovingInteraction",
            "com.simibubi.create.content.kinetics.transmission.sequencer.SequencedGearshiftBlock",
            "com.simibubi.create.content.logistics.depot.EjectorBlock",
            "com.simibubi.create.content.logistics.packager.PackagerBlock",
            "com.simibubi.create.content.redstone.diodes.BrassDiodeBlock",
            "com.simibubi.create.content.redstone.diodes.ToggleLatchBlock",
            "com.simibubi.create.content.redstone.link.LinkHandler",
            "com.simibubi.create.content.redstone.thresholdSwitch.ThresholdSwitchBlock",
            "com.simibubi.create.content.trains.bogey.AbstractBogeyBlock",
            "com.simibubi.create.content.trains.station.StationBlock");

    private UmbrellaTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("umbrellas", UmbrellaTests::umbrellas);
        tests.put("umbrella_blocks", UmbrellaTests::blocks);
        if (net.neoforged.fml.ModList.get().isLoaded("curios")) tests.put("umbrella_drifts", UmbrellaTests::drifts);
        if (Feature.WRENCHBRELLA.available()) {
            tests.put("wrenchbrella_turns", UmbrellaTests::turns);
            tests.put("wrenchbrella_wrenches", UmbrellaTests::wrenches);
        }
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    private static ItemStack enchanted(GameTestHelper h, String id) {
        ItemStack stack = stack(id);
        stack.enchant(h.getLevel().holderOrThrow(Enchantments.UNBREAKING), 2);
        stack.setDamageValue(7);
        return stack;
    }

    private static boolean kept(GameTestHelper h, ItemStack stack) {
        return stack.getDamageValue() == 7 && EnchantmentHelper.getItemEnchantmentLevel(h.getLevel().holderOrThrow(Enchantments.UNBREAKING), stack) == 2;
    }

    private static ItemStack craft(GameTestHelper h, ItemStack... in) {
        var input = CraftingInput.of(2, 2, List.of(in));
        return h.getLevel().recipeAccess().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel()).map(r -> r.value().assemble(input)).orElse(ItemStack.EMPTY);
    }

    private static void umbrellas(GameTestHelper h) {
        ItemStack wool = stack("minecraft:white_wool");
        for (Umbrellas.Tier tier : Umbrellas.Tier.values()) {
            ItemStack spear = enchanted(h, "minecraft:" + tier.id() + "_spear"), umbrella = stack("bloodforge:" + tier.id() + "_umbrella");
            check(h, umbrella.is(ItemTags.SPEARS), tier + " isn't a spear");
            check(h, !umbrella.has(DataComponents.KINETIC_WEAPON) && umbrella.has(DataComponents.BLOCKS_ATTACKS), tier + " charges, or doesn't block");
            for (var part : List.of(DataComponents.PIERCING_WEAPON, DataComponents.ATTRIBUTE_MODIFIERS, DataComponents.MAX_DAMAGE, DataComponents.ENCHANTABLE, DataComponents.DAMAGE_RESISTANT)) {
                check(h, java.util.Objects.equals(umbrella.get(part), spear.get(part)), tier + " differs from its spear: " + part);
            }
            ItemStack made = craft(h, spear, wool, wool, wool);
            check(h, made.is(umbrella.getItem()) && kept(h, made), tier + " crafted into " + made);
        }
        h.succeed();
    }

    private static FakePlayer player(GameTestHelper h) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "mary"));
        player.snapTo(h.absoluteVec(new Vec3(5.5, 1, 5.5)));
        player.setXRot(-90);
        return player;
    }

    private static void blocks(GameTestHelper h) {
        var level = h.getLevel();
        var husk = h.spawnWithNoFreeWill(EntityType.HUSK, new BlockPos(5, 1, 5));
        husk.setYRot(0);
        husk.yHeadRot = 0;
        husk.setXRot(0);
        husk.setItemInHand(InteractionHand.MAIN_HAND, stack("bloodforge:iron_umbrella"));
        var ahead = EntityType.ARROW.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
        ahead.setPos(husk.position().add(0, 1, 3));
        husk.startUsingItem(InteractionHand.MAIN_HAND);
        h.runAfterDelay(10, () -> {
            check(h, com.kragnoth.bloodforge.metal.Umbrella.raised(husk), "isn't open");
            float before = husk.getHealth();
            husk.hurtServer(level, level.damageSources().arrow(ahead, null), 6);
            check(h, husk.getHealth() == before, "an arrow from the front did " + (before - husk.getHealth()));
            ahead.setPos(husk.position().add(0, 1, -3));
            husk.hurtServer(level, level.damageSources().arrow(ahead, null), 6);
            check(h, husk.getHealth() < before, "blocks from behind");
            h.succeed();
        });
    }

    private static void fall(FakePlayer player, double blocks, double step) {
        player.setOnGround(false);
        for (double fallen = 0; fallen < blocks; fallen += step) {
            player.setPos(player.position().add(0, -step, 0));
            player.fallDistance += step;
            net.neoforged.neoforge.event.EventHooks.firePlayerTickPre(player);
        }
    }

    private static void drifts(GameTestHelper h) {
        FakePlayer player = player(h);
        top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).orElseThrow().reset();  // done for real players as they join
        var up = player.position().add(0, 60, 0);
        player.setPos(up);
        fall(player, 10, 0.4);
        check(h, player.fallDistance > 9, "drifts without an umbrella");
        for (String umbrella : Feature.WRENCHBRELLA.available() ? List.of("iron_umbrella", "wrenchbrella", "wrenchbrella_hook") : List.of("iron_umbrella")) {
            var belt = top.theillusivec4.curios.api.CuriosApi.getCuriosInventory(player).orElseThrow().getStacksHandler("belt");
            check(h, belt.isPresent(), "no belt slot");
            check(h, stack("bloodforge:" + umbrella).is(TagKey.create(Registries.ITEM, Identifier.parse("curios:belt"))), umbrella + " doesn't fit the belt");
            belt.get().getStacks().setStackInSlot(0, stack("bloodforge:" + umbrella));
            player.setPos(up);
            player.setOnGround(true);
            player.fallDistance = 0;
            net.neoforged.neoforge.event.EventHooks.firePlayerTickPre(player);
            fall(player, 1.2, 0.4);
            check(h, !com.kragnoth.bloodforge.metal.Drift.open(player), umbrella + " opens in a jump");
            fall(player, 10, 0.4);
            check(h, com.kragnoth.bloodforge.metal.Drift.open(player) && player.fallDistance == 0, umbrella + " doesn't break the fall: " + player.fallDistance);
            player.setShiftKeyDown(true);
            fall(player, 8, 0.4);
            check(h, !com.kragnoth.bloodforge.metal.Drift.open(player) && player.fallDistance > 7, umbrella + " can't be let go");
            player.setShiftKeyDown(false);
        }
        h.succeed();
    }

    private static void turns(GameTestHelper h) {
        FakePlayer player = player(h);
        ItemStack point = craft(h, enchanted(h, "bloodforge:iron_umbrella"), stack("create:wrench"), ItemStack.EMPTY, ItemStack.EMPTY);
        check(h, point.is(stack("bloodforge:wrenchbrella").getItem()) && kept(h, point), "crafted into " + point);
        TagKey<net.minecraft.world.item.Item> wrench = TagKey.create(Registries.ITEM, Identifier.parse("c:tools/wrench"));
        check(h, !point.is(wrench) && point.is(ItemTags.SPEARS), "point out should be a spear");
        player.setItemInHand(InteractionHand.MAIN_HAND, point);
        player.gameMode.useItem(player, h.getLevel(), point, InteractionHand.MAIN_HAND);
        check(h, player.getMainHandItem().is(point.getItem()), "turned without sneaking");
        player.stopUsingItem();
        player.setShiftKeyDown(true);
        player.gameMode.useItem(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        ItemStack hook = player.getMainHandItem();
        check(h, hook.is(stack("bloodforge:wrenchbrella_hook").getItem()) && kept(h, hook), "turned into " + hook);
        check(h, hook.is(wrench) && !hook.is(ItemTags.SPEARS), "hook out should be a wrench");
        player.gameMode.useItem(player, h.getLevel(), hook, InteractionHand.MAIN_HAND);
        check(h, player.getMainHandItem() == hook, "a held button spins it");
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(hook));
        player.gameMode.useItem(player, h.getLevel(), hook, InteractionHand.MAIN_HAND);
        check(h, player.getMainHandItem().is(point.getItem()) && kept(h, player.getMainHandItem()), "turned back into " + player.getMainHandItem());
        // at a block it stays as it is
        player.getCooldowns().removeCooldown(player.getCooldowns().getCooldownGroup(point));
        player.setXRot(90);
        h.setBlock(new BlockPos(5, 0, 5), net.minecraft.world.level.block.Blocks.STONE);
        player.gameMode.useItem(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        check(h, player.getMainHandItem().is(point.getItem()), "turned at a block");
        h.succeed();
    }

    private static void wrenches(GameTestHelper h) {
        for (String name : PATCHED) {
            try {
                Class.forName(name, false, UmbrellaTests.class.getClassLoader());
            } catch (Throwable e) {
                h.fail(Component.literal(name + ": " + e));
            }
        }
        var level = h.getLevel();
        FakePlayer player = player(h);
        BlockPos at = new BlockPos(5, 2, 7);
        for (String weapon : List.of("wrenchbrella", "wrenchbrella_hook")) {
            boolean hook = weapon.endsWith("hook");
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack("bloodforge:" + weapon));
            h.setBlock(at, BuiltInRegistries.BLOCK.getValue(Identifier.parse("create:shaft")).defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            BlockPos pos = h.absolutePos(at);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            check(h, (level.getBlockState(pos).getValue(BlockStateProperties.AXIS) != Direction.Axis.Y) == hook, weapon + " on a shaft: " + level.getBlockState(pos));
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            check(h, level.getBlockState(pos).isAir() == hook, weapon + " sneaking at a shaft: " + level.getBlockState(pos));
            // one of the places that ask for Create's own wrench
            var cart = EntityType.MINECART.create(level, net.minecraft.world.entity.EntitySpawnReason.COMMAND);
            cart.snapTo(h.absoluteVec(new Vec3(3.5, 1, 5.5)));
            level.addFreshEntity(cart);
            player.setShiftKeyDown(false);
            net.neoforged.neoforge.common.NeoForge.EVENT_BUS.post(new net.neoforged.neoforge.event.entity.player.AttackEntityEvent(player, cart));
            check(h, cart.isRemoved() == hook, weapon + " on a minecart");
            cart.discard();
            h.setBlock(at, net.minecraft.world.level.block.Blocks.AIR);
        }
        h.succeed();
    }
}
