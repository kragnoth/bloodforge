package com.kragnoth.bloodforge.gametest;

import com.blackgear.vanillabackport.common.registries.items.ModDataComponents;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.metal.Alloy;
import com.kragnoth.bloodforge.metal.AlloyGear;
import com.mojang.authlib.GameProfile;
import java.io.UncheckedIOException;
import java.io.IOException;
import java.util.stream.Collectors;
import com.google.gson.JsonParser;
import net.minecraft.world.entity.ai.attributes.Attribute;
import net.minecraft.core.Holder;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.ThrownTrident;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.function.Consumer;

final class GearTests {
    private static final net.minecraft.tags.TagKey<net.minecraft.world.item.Item> SPEARS = net.minecraft.tags.TagKey.create(Registries.ITEM, ResourceLocation.withDefaultNamespace("spears"));
    private static final BlockPos MIDDLE = new BlockPos(5, 1, 5);

    private GearTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("link_gear_data", GearTests::data);
        tests.put("link_gear_scale", GearTests::scale);
        tests.put("link_gear_strikes", GearTests::strikes);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, message);
    }

    private static ItemStack stack(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.parse(id)));
    }

    private static void data(GameTestHelper h) {
        for (Alloy alloy : Alloy.values()) {
            List<String> pieces = new ArrayList<>(AlloyGear.TOOLS);
            AlloyGear.ARMOR.forEach(type -> pieces.add(type.getName()));
            double armor = 0;
            for (String piece : pieces) {
                ItemStack stack = stack("bloodforge:" + alloy.id() + "_" + piece);
                check(h, !stack.isEmpty() && stack.getMaxDamage() > 300, alloy.id() + " " + piece + " is missing");
                check(h, stack.is(ItemTags.DURABILITY_ENCHANTABLE), alloy.id() + " " + piece + " can't be enchanted");
                check(h, h.getLevel().getRecipeManager().byKey((Bloodforge.id("gear/" + alloy.id() + "_" + piece))).isPresent(), alloy.id() + " " + piece + " has no recipe");
                check(h, stack.getItem().isValidRepairItem(stack, stack("bloodforge:" + alloy.id() + "_ingot")), alloy.id() + " " + piece + " can't be repaired");
                check(h, stack.has(DataComponents.FIRE_RESISTANT) == (alloy == Alloy.PRIMORDIAL), alloy.id() + " " + piece + " in fire");
                if (stack.getItem() instanceof net.minecraft.world.item.ArmorItem) {
                    var modifiers = stack.getAttributeModifiers().modifiers();
                    armor += modifiers.stream().filter(m -> m.attribute().is(Attributes.ARMOR)).mapToDouble(m -> m.modifier().amount()).sum();
                    check(h, modifiers.stream().anyMatch(m -> m.modifier().id().getPath().startsWith("alloy_armor/")), alloy.id() + " " + piece + " has no bonus");
                }
            }
            check(h, armor == 20, alloy.id() + " armour adds up to " + armor);
        }
        h.succeed();
    }

    private static double sum(ItemStack stack, Holder<Attribute> attribute) {
        return stack.getAttributeModifiers().modifiers().stream().filter(m -> m.attribute().is(attribute) && !m.modifier().id().getPath().startsWith("alloy_armor/")).mapToDouble(m -> m.modifier().amount()).sum();
    }

    /** Alloys easier than netherite sit between diamond and netherite, the others match it, and the Hephaestus parts agree. */
    private static void scale(GameTestHelper h) {
        for (Alloy alloy : Alloy.values()) {
            boolean strong = alloy == Alloy.VOIDFORGED || alloy == Alloy.PRIMORDIAL;
            String name = "bloodforge:" + alloy.id() + "_";
            for (var type : AlloyGear.ARMOR) {
                ItemStack mine = stack(name + type.getName()), diamond = stack("minecraft:diamond_" + type.getName()), netherite = stack("minecraft:netherite_" + type.getName());
                ItemStack like = strong ? netherite : diamond;
                for (var attribute : List.of(Attributes.ARMOR, Attributes.ARMOR_TOUGHNESS, Attributes.KNOCKBACK_RESISTANCE)) {
                    check(h, Math.abs(sum(mine, attribute) - sum(like, attribute)) < 0.001, name + type.getName() + " " + attribute.getRegisteredName() + ": " + sum(mine, attribute) + ", expected " + sum(like, attribute));
                }
                check(h, strong || mine.getMaxDamage() < netherite.getMaxDamage(), name + type.getName() + " outlasts netherite");
            }
            var limit = strong ? BlockTags.INCORRECT_FOR_NETHERITE_TOOL : BlockTags.INCORRECT_FOR_DIAMOND_TOOL;
            for (String tool : List.of("pickaxe", "axe", "shovel", "hammer")) {
                ItemStack mine = stack(name + tool);
                if (mine.isEmpty()) continue;
                check(h, mine.get(DataComponents.TOOL).rules().stream().anyMatch(rule -> rule.correctForDrops().equals(Optional.of(false)) && rule.blocks().unwrapKey().equals(Optional.of(limit))), name + tool + " has another mining level");
                if (!tool.equals("axe") && !tool.equals("shovel")) check(h, mine.isCorrectToolForDrops(Blocks.OBSIDIAN.defaultBlockState()), name + tool + " can't mine obsidian");
            }
            double damage = sum(stack(name + "sword"), Attributes.ATTACK_DAMAGE), netherite = sum(stack("minecraft:netherite_sword"), Attributes.ATTACK_DAMAGE);
            check(h, strong ? damage > netherite : damage <= netherite && damage > sum(stack("minecraft:diamond_sword"), Attributes.ATTACK_DAMAGE), name + "sword does " + damage);
            ItemStack spear = stack(name + "spear"), like = stack(strong ? "minecraft:netherite_spear" : "minecraft:diamond_spear");
            check(h, spear.is(SPEARS) && spear.get(ModDataComponents.KINETIC_WEAPON.get()).equals(like.get(ModDataComponents.KINETIC_WEAPON.get())), name + "spear isn't a spear like " + like);
            check(h, sum(spear, Attributes.ATTACK_SPEED) == sum(like, Attributes.ATTACK_SPEED) && sum(spear, Attributes.ATTACK_DAMAGE) >= sum(like, Attributes.ATTACK_DAMAGE), name + "spear does " + sum(spear, Attributes.ATTACK_DAMAGE));
            var part = JsonParser.parseString(read(h, "hephaestus_tools/materials/" + alloy.id())).getAsJsonObject().getAsJsonObject("head_stats");
            check(h, part.get("tier").getAsInt() == (strong ? 5 : 3), alloy.id() + " part tier " + part.get("tier"));
            var plating = JsonParser.parseString(read(h, "hephaestus_armory/armor_materials/" + alloy.id())).getAsJsonObject().getAsJsonObject("chestplate");
            check(h, plating.get("toughness").getAsDouble() == (strong ? 3 : 2) && plating.has("knockback_resistance") == strong, alloy.id() + " plating " + plating);
        }
        h.succeed();
    }

    private static String read(GameTestHelper h, String path) {
        try (var reader = h.getLevel().getServer().getResourceManager().getResourceOrThrow(Bloodforge.id(path + ".json")).openAsReader()) {
            return reader.lines().collect(Collectors.joining("\n"));
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
    }

    private static float hit(GameTestHelper h, FakePlayer player, String weapon, String target) {
        return hit(h, player, weapon, target, false);
    }

    private static float hit(GameTestHelper h, FakePlayer player, String weapon, String target, boolean thrown) {
        var level = h.getLevel();
        player.setItemInHand(InteractionHand.MAIN_HAND, thrown ? ItemStack.EMPTY : stack(weapon));
        var victim = (LivingEntity) BuiltInRegistries.ENTITY_TYPE.get(ResourceLocation.parse(target)).create(level);
        victim.moveTo(h.absoluteVec(Vec3.atBottomCenterOf(MIDDLE.east(2))));
        level.addFreshEntity(victim);
        float before = victim.getHealth();
        victim.hurt(thrown ? level.damageSources().trident(new ThrownTrident(level, player, stack(weapon)), player) : level.damageSources().playerAttack(player), 10);
        float dealt = before - Math.max(0, victim.getHealth());
        victim.discard();
        return dealt;
    }

    private static void strikes(GameTestHelper h) {
        var level = h.getLevel();
        FakePlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "fighter"));
        player.moveTo(h.absoluteVec(Vec3.atBottomCenterOf(MIDDLE)));
        level.addNewPlayer(player);
        player.setHealth(player.getMaxHealth() / 2);
        check(h, Math.abs(hit(h, player, "minecraft:iron_sword", "minecraft:iron_golem") - 10) < 0.01, "a plain sword changed");
        for (String weapon : List.of("sword", "axe", "spear", "umbrella", "destructor_hammer")) {
            float dealt = hit(h, player, "bloodforge:blood_steel_" + weapon, "minecraft:iron_golem");
            check(h, Math.abs(dealt - 11.75F) < 0.01, "blood steel " + weapon + ": " + dealt);
        }
        float javelin = hit(h, player, "bloodforge:blood_steel_spear", "minecraft:iron_golem", true);
        check(h, Math.abs(javelin - 11.75F) < 0.01, "thrown blood steel spear: " + javelin);
        check(h, Math.abs(hit(h, player, "minecraft:iron_spear", "minecraft:iron_golem", true) - 10) < 0.01, "a plain thrown spear changed");
        check(h, Math.abs(hit(h, player, "bloodforge:auric_thaumium_sword", "minecraft:iron_golem") - 10) < 0.01, "auric on a golem");
        float plain = hit(h, player, "minecraft:iron_sword", "thaumaturge:eldritch_guardian"), auric = hit(h, player, "bloodforge:auric_thaumium_sword", "thaumaturge:eldritch_guardian");
        check(h, plain > 0 && Math.abs(auric / plain - 1.3F) < 0.01, "auric on a guardian: " + auric + " against " + plain);
        int before = AnimaHelper.getAnima(player).getCurrentEV();
        hit(h, player, "bloodforge:sanguine_thaumium_sword", "minecraft:iron_golem");
        check(h, AnimaHelper.getAnima(player).getCurrentEV() - before == 150, "blood paid: " + (AnimaHelper.getAnima(player).getCurrentEV() - before));
        hit(h, player, "bloodforge:primordial_sword", "minecraft:iron_golem");
        hit(h, player, "bloodforge:voidforged_sword", "minecraft:chicken");
        check(h, level.getEntitiesOfClass(ItemEntity.class, player.getBoundingBox().inflate(6)).stream().anyMatch(drop -> drop.getItem().is(stack("neovitae:raw_spiritus").getItem())), "no Spiritus");
        player.discard();
        h.succeed();
    }
}
