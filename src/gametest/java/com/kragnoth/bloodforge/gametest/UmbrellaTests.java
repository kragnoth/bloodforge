package com.kragnoth.bloodforge.gametest;

import com.blackgear.vanillabackport.common.registries.items.ModDataComponents;
import net.minecraft.world.Difficulty;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.monster.AbstractSkeleton;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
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
import net.minecraft.resources.ResourceLocation;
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

import java.util.WeakHashMap;
import java.util.Set;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class UmbrellaTests {
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SPEARS = net.minecraft.tags.TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("spears"));
    /** What WrenchChecksMixin patches: loading them fails if Create drops one of these checks. */
    private static final List<String> PATCHED = List.of(
            "com.simibubi.create.content.contraptions.AbstractContraptionEntity",
            "com.simibubi.create.content.contraptions.actors.trainControls.ControlsInteractionBehaviour",
            "com.simibubi.create.content.contraptions.elevator.ElevatorContactBlock",
            "com.simibubi.create.content.contraptions.glue.SuperGlueHandler",
            "com.simibubi.create.content.contraptions.minecart.MinecartCouplingItem",
            "com.simibubi.create.content.contraptions.minecart.MinecartEvents",
            "com.simibubi.create.content.contraptions.mounted.MinecartContraptionItem",
            "com.simibubi.create.content.contraptions.wrench.RadialWrenchHandler",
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
        NeoForge.EVENT_BUS.addListener((LivingShieldBlockEvent event) -> { if (event.getBlocked()) BLOCKED.merge(event.getEntity(), 1, Integer::sum); });
        NeoForge.EVENT_BUS.addListener(UmbrellaTests::hurt);
        tests.put("fight_zombie", h -> fight(h, EntityType.ZOMBIE, Items.AIR));
        tests.put("fight_spider", h -> fight(h, EntityType.SPIDER, Items.AIR));
        tests.put("fight_skeleton", h -> fight(h, EntityType.SKELETON, Items.BOW));
        tests.put("fight_vindicator", h -> fight(h, EntityType.VINDICATOR, Items.IRON_AXE));
        tests.put("fight_blast", UmbrellaTests::blast);
        if (net.neoforged.fml.ModList.get().isLoaded("curios")) tests.put("umbrella_drifts", UmbrellaTests::drifts);
        if (Feature.WRENCHBRELLA.available()) {
            tests.put("wrenchbrella_turns", UmbrellaTests::turns);
            tests.put("wrenchbrella_wrenches", UmbrellaTests::wrenches);
        }
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, message);
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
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
        return h.getLevel().getRecipeManager().getRecipeFor(RecipeType.CRAFTING, input, h.getLevel()).map(r -> r.value().assemble(input, h.getLevel().registryAccess())).orElse(ItemStack.EMPTY);
    }

    private static void umbrellas(GameTestHelper h) {
        ItemStack wool = stack("minecraft:white_wool");
        for (Umbrellas.Tier tier : Umbrellas.Tier.values()) {
            ItemStack spear = enchanted(h, "minecraft:" + tier.id() + "_spear"), umbrella = stack("bloodforge:" + tier.id() + "_umbrella");
            check(h, umbrella.is(SPEARS), tier + " isn't a spear");
            check(h, !umbrella.has(ModDataComponents.KINETIC_WEAPON.get()) && umbrella.canPerformAction(net.neoforged.neoforge.common.ItemAbilities.SHIELD_BLOCK), tier + " charges, or doesn't block");
            for (var part : List.of(ModDataComponents.PIERCING_WEAPON.get(), DataComponents.ATTRIBUTE_MODIFIERS, DataComponents.MAX_DAMAGE, DataComponents.FIRE_RESISTANT)) {
                check(h, java.util.Objects.equals(umbrella.get(part), spear.get(part)), tier + " differs from its spear: " + part);
            }
            ItemStack made = craft(h, spear, wool, wool, wool);
            check(h, made.is(umbrella.getItem()) && kept(h, made), tier + " crafted into " + made);
        }
        h.succeed();
    }

    private static FakePlayer player(GameTestHelper h) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "mary"));
        player.moveTo(h.absoluteVec(new Vec3(5.5, 1, 5.5)));
        player.setXRot(-90);
        return player;
    }

    /** Hits stopped by each holder's umbrella. */
    private static final Map<Entity, Integer> BLOCKED = new WeakHashMap<>();

    /** Holders hurt by something the game itself places in front of them. */
    private static final Set<Entity> PIERCED = Collections.newSetFromMap(new WeakHashMap<>());

    private static void hurt(LivingDamageEvent.Pre event) {
        Vec3 from = event.getSource().getSourcePosition();
        if (from == null || event.getNewDamage() <= 0 || !(event.getEntity() instanceof Player player)) return;
        Vec3 to = from.subtract(player.position()).multiply(1, 0, 1);
        if (to.dot(player.calculateViewVector(0, player.getYHeadRot())) > 0) PIERCED.add(player);
    }

    /** A mob fights a player by its own AI: nothing gets through from the front, and it hurts from behind. */
    private static void fight(GameTestHelper h, EntityType<? extends Mob> type, Item weapon) {
        var level = h.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(h.absoluteVec(new Vec3(4.5, 1, 2.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack("bloodforge:iron_umbrella"));
        level.addFreshEntity(player);
        Mob mob = h.spawn(type, new BlockPos(4, 1, 7));
        mob.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));  // the sun is out
        mob.setItemSlot(EquipmentSlot.MAINHAND, new ItemStack(weapon));
        if (mob instanceof AbstractSkeleton skeleton) skeleton.reassessWeaponGoal();
        boolean axe = weapon == Items.IRON_AXE;
        boolean[] away = {false};
        h.onEachTick(() -> {
            if (!player.isAlive() || h.testInfo.isDone()) return;
            mob.setTarget(player);
            if (h.getTick() % 100 == 99) {  // pushed into a corner, a spider climbs the wall and stays there
                player.setPos(h.absoluteVec(new Vec3(4.5, 1, 2.5)));
                mob.setPos(h.absoluteVec(new Vec3(4.5, 1, 7.5)));
            }
            Vec3 to = mob.position().subtract(player.position());
            float turn = (float) Math.toDegrees(Math.atan2(-to.x, to.z)) + (away[0] ? 180 : 0);
            player.setYRot(turn);
            player.yHeadRot = player.yBodyRot = turn;
            int blocked = BLOCKED.getOrDefault(player, 0);
            if (axe && blocked > 0) {
                check(h, player.getCooldowns().isOnCooldown(player.getMainHandItem().getItem()) && !player.isUsingItem(), "an axe doesn't knock it down");
                check(h, player.getHealth() == 20, "the axe got through: " + player.getHealth());
                end(h, player, mob);
                return;
            }
            if (!player.isUsingItem()) player.startUsingItem(InteractionHand.MAIN_HAND);
            if (!away[0]) {
                check(h, !PIERCED.contains(player), "got through from the front after " + blocked + " blocked, held for " + player.getTicksUsingItem() + ": " + player.getHealth());
                // an arrow over the top of the head lands behind it, and passes a vanilla shield as well
                player.setHealth(20);
                if (blocked >= 3) away[0] = true;
            } else if (player.getHealth() < 20) end(h, player, mob);
        });
    }

    private static void end(GameTestHelper h, Player player, Mob mob) {
        player.discard();
        mob.discard();
        h.succeed();
    }

    private static void blast(GameTestHelper h) {
        var level = h.getLevel();
        level.getServer().setDifficulty(Difficulty.NORMAL, true);
        Player player = h.makeMockPlayer(GameType.SURVIVAL);
        player.setPos(h.absoluteVec(new Vec3(4.5, 1, 4.5)));
        player.setItemInHand(InteractionHand.MAIN_HAND, stack("bloodforge:iron_umbrella"));
        level.addFreshEntity(player);
        player.setYRot(0);
        player.yHeadRot = player.yBodyRot = 0;
        player.startUsingItem(InteractionHand.MAIN_HAND);
        h.runAfterDelay(10, () -> {
            Vec3 at = player.position();
            // shields only stop blasts that come from something
            Mob creeper = h.spawnWithNoFreeWill(EntityType.CREEPER, new BlockPos(4, 1, 6));
            creeper.setPos(at.x, at.y, at.z + 2);
            level.explode(creeper, at.x, at.y, at.z + 2, 3, Level.ExplosionInteraction.NONE);
            check(h, player.getHealth() == 20 && BLOCKED.getOrDefault(player, 0) == 1, "a blast in front did " + (20 - player.getHealth()));
            check(h, player.getMainHandItem().getDamageValue() > 0, "blocking is free");
            creeper.setPos(at.x, at.y, at.z - 2);
            level.explode(creeper, at.x, at.y, at.z - 2, 3, Level.ExplosionInteraction.NONE);
            check(h, player.getHealth() < 20, "a blast behind did nothing");
            player.discard();
            creeper.discard();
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
            check(h, stack("bloodforge:" + umbrella).is(TagKey.create(Registries.ITEM, ResourceLocation.parse("curios:belt"))), umbrella + " doesn't fit the belt");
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
        TagKey<net.minecraft.world.item.Item> wrench = TagKey.create(Registries.ITEM, ResourceLocation.parse("c:tools/wrench"));
        check(h, !point.is(wrench) && point.is(SPEARS), "point out should be a spear");
        player.setItemInHand(InteractionHand.MAIN_HAND, point);
        player.gameMode.useItem(player, h.getLevel(), point, InteractionHand.MAIN_HAND);
        check(h, player.getMainHandItem().is(point.getItem()), "turned without sneaking");
        player.stopUsingItem();
        player.setShiftKeyDown(true);
        player.gameMode.useItem(player, h.getLevel(), player.getMainHandItem(), InteractionHand.MAIN_HAND);
        ItemStack hook = player.getMainHandItem();
        check(h, hook.is(stack("bloodforge:wrenchbrella_hook").getItem()) && kept(h, hook), "turned into " + hook);
        check(h, hook.is(wrench) && !hook.is(SPEARS), "hook out should be a wrench");
        player.gameMode.useItem(player, h.getLevel(), hook, InteractionHand.MAIN_HAND);
        check(h, player.getMainHandItem() == hook, "a held button spins it");
        player.getCooldowns().removeCooldown(hook.getItem());
        player.gameMode.useItem(player, h.getLevel(), hook, InteractionHand.MAIN_HAND);
        check(h, player.getMainHandItem().is(point.getItem()) && kept(h, player.getMainHandItem()), "turned back into " + player.getMainHandItem());
        // at a block it stays as it is
        player.getCooldowns().removeCooldown(point.getItem());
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
                h.fail(name + ": " + e);
            }
        }
        var level = h.getLevel();
        FakePlayer player = player(h);
        BlockPos at = new BlockPos(5, 2, 7);
        for (String weapon : List.of("wrenchbrella", "wrenchbrella_hook")) {
            boolean hook = weapon.endsWith("hook");
            player.setShiftKeyDown(false);
            player.setItemInHand(InteractionHand.MAIN_HAND, stack("bloodforge:" + weapon));
            h.setBlock(at, BuiltInRegistries.BLOCK.get(ResourceLocation.parse("create:shaft")).defaultBlockState().setValue(BlockStateProperties.AXIS, Direction.Axis.Y));
            BlockPos pos = h.absolutePos(at);
            var hit = new BlockHitResult(Vec3.atCenterOf(pos), Direction.NORTH, pos, false);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            check(h, (level.getBlockState(pos).getValue(BlockStateProperties.AXIS) != Direction.Axis.Y) == hook, weapon + " on a shaft: " + level.getBlockState(pos));
            player.setShiftKeyDown(true);
            player.gameMode.useItemOn(player, level, player.getMainHandItem(), InteractionHand.MAIN_HAND, hit);
            check(h, level.getBlockState(pos).isAir() == hook, weapon + " sneaking at a shaft: " + level.getBlockState(pos));
            // one of the places that ask for Create's own wrench
            var cart = EntityType.MINECART.create(level);
            cart.moveTo(h.absoluteVec(new Vec3(3.5, 1, 5.5)));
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
