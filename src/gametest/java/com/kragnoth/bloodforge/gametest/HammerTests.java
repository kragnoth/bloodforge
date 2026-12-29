package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.common.item.soul.SentientToolHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.metal.Hammers;
import com.kragnoth.bloodforge.metal.Hammers.Metal;
import com.kragnoth.bloodforge.metal.Hammers.Size;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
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
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayer;
import pro.mikey.justhammers.HammerItem;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class HammerTests {
    private HammerTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("hammer_data", HammerTests::data);
        tests.put("hammer_digs", HammerTests::digs);
        tests.put("hammer_void_and_sentient", HammerTests::specials);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static ItemStack hammer(Metal metal, Size size) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Bloodforge.id(Hammers.name(metal, size))));
    }

    private static void data(GameTestHelper h) {
        var tag = TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("justhammers", "hammer"));
        for (Metal metal : Metal.values()) {
            int before = 0;
            for (Size size : Size.values()) {
                ItemStack stack = hammer(metal, size);
                String name = Hammers.name(metal, size);
                check(h, stack.getItem() instanceof HammerItem, name + " is not a hammer");
                check(h, stack.is(tag) && stack.is(ItemTags.PICKAXES) && stack.is(ItemTags.MINING_ENCHANTABLE) && stack.is(ItemTags.DURABILITY_ENCHANTABLE), name + " misses tags");
                check(h, stack.getMaxDamage() > before, name + " doesn't outlast the size below");
                before = stack.getMaxDamage();
                check(h, h.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Bloodforge.id("hammers/" + name))).isPresent(), name + " has no recipe");
            }
        }
        h.succeed();
    }

    /** Digs down into a slab of stone and counts what is gone. */
    private static int dig(GameTestHelper h, ItemStack stack, Block block) {
        BlockPos top = new BlockPos(5, 6, 5);
        BlockPos.betweenClosed(2, 1, 2, 8, 6, 8).forEach(pos -> h.setBlock(pos, block));
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "digger"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        BlockPos at = h.absolutePos(top);
        player.snapTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 90);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.destroyBlock(at);
        int gone = 0;
        for (BlockPos pos : BlockPos.betweenClosed(2, 1, 2, 8, 6, 8)) if (h.getBlockState(pos).isAir()) gone++;
        return gone;
    }

    private static void digs(GameTestHelper h) {
        int[] blocks = {9, 27, 25, 75, 125};
        for (Metal metal : Metal.values()) {
            for (Size size : Size.values()) {
                ItemStack stack = hammer(metal, size);
                int gone = dig(h, stack, Blocks.STONE);
                check(h, gone == blocks[size.ordinal()], Hammers.name(metal, size) + " dug " + gone);
                check(h, stack.getDamageValue() == gone, Hammers.name(metal, size) + " wore by " + stack.getDamageValue() + " for " + gone);
            }
        }
        check(h, dig(h, hammer(Metal.COPPER, Size.PLAIN), Blocks.OBSIDIAN) == 1, "copper digs obsidian");
        check(h, dig(h, hammer(Metal.THAUMIUM, Size.PLAIN), Blocks.OBSIDIAN) == 9, "thaumium doesn't dig obsidian");
        h.succeed();
    }

    private static void specials(GameTestHelper h) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "holder"));
        ItemStack hollow = hammer(Metal.VOID, Size.DESTRUCTOR);
        hollow.setDamageValue(50);
        player.tickCount = 40;
        hollow.getItem().inventoryTick(hollow, h.getLevel(), player, EquipmentSlot.MAINHAND);
        check(h, hollow.getDamageValue() == 49, "void hammer doesn't mend: " + hollow.getDamageValue());

        ItemStack sentient = hammer(Metal.SENTIENT, Size.PLAIN);
        var stone = Blocks.STONE.defaultBlockState();
        float plain = sentient.getDestroySpeed(stone);
        SentientToolHelper.setDigSpeedBonus(sentient, 3);
        check(h, sentient.getDestroySpeed(stone) == plain + 3, "Spiritus doesn't speed the hammer up");
        sentient.getItem().inventoryTick(sentient, h.getLevel(), player, EquipmentSlot.MAINHAND);
        check(h, sentient.getDestroySpeed(stone) == plain, "speed stays without Spiritus");
        check(h, sentient.get(DataComponents.TOOL) != null, "no tool");
        h.succeed();
    }
}
