package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

/** Axes that take whole trees down. */
final class SawTests {
    private SawTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("saw_off", SawTests::off);
        tests.put("saw_tree", h -> fells(h, false));
        tests.put("saw_enchanted", h -> fells(h, true));
        tests.put("saw_sneak", SawTests::sneak);
        tests.put("saw_building", SawTests::building);
        tests.put("saw_high", SawTests::high);
        tests.put("saw_neighbours", SawTests::neighbours);
        tests.put("saw_mangrove", SawTests::mangrove);
        tests.put("saw_wear", SawTests::wear);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    /** A trunk of four on dirt, under leaves that grew there. */
    private static void tree(GameTestHelper h, int x, int z, Block log, Block leaves) {
        h.setBlock(new BlockPos(x, 1, z), Blocks.DIRT);
        for (int y = 2; y <= 5; y++) h.setBlock(new BlockPos(x, y, z), log);
        for (BlockPos pos : BlockPos.betweenClosed(x - 1, 4, z - 1, x + 1, 6, z + 1)) {
            int far = Math.abs(pos.getX() - x) + Math.abs(pos.getZ() - z) + Math.max(0, pos.getY() - 5);
            if (far > 0) h.setBlock(pos, leaves.defaultBlockState().setValue(LeavesBlock.DISTANCE, far));
        }
    }

    private static int count(GameTestHelper h, Block block) {
        int count = 0;
        for (BlockPos pos : BlockPos.betweenClosed(0, 1, 0, 9, 7, 9)) if (h.getBlockState(pos).is(block)) count++;
        return count;
    }

    private static ItemStack axe(GameTestHelper h, boolean enchanted) {
        ItemStack axe = new ItemStack(Items.IRON_AXE);
        if (enchanted) axe.enchant(h.getLevel().holderOrThrow(ResourceKey.create(Registries.ENCHANTMENT, Bloodforge.id("sawing"))), 1);
        return axe;
    }

    /** Both switches are only looked at when the block breaks, so tests running side by side don't meet. */
    private static void chop(GameTestHelper h, BlockPos at, ItemStack axe, boolean sneak, boolean enchantment, boolean all) {
        FakePlayer player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "paul"));
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        player.snapTo(h.absolutePos(at).getCenter());
        player.setShiftKeyDown(sneak);
        player.setItemInHand(InteractionHand.MAIN_HAND, axe);
        Feature.SAW_ENCHANTMENT.set(enchantment);
        Feature.SAW_AXES.set(all);
        try {
            player.gameMode.destroyBlock(h.absolutePos(at));
        } finally {
            Feature.SAW_ENCHANTMENT.set(false);
            Feature.SAW_AXES.set(false);
        }
    }

    private static void off(GameTestHelper h) {
        tree(h, 4, 4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        chop(h, new BlockPos(4, 2, 4), axe(h, true), false, false, false);
        h.runAfterDelay(60, () -> {
            check(h, count(h, Blocks.OAK_LOG) == 3, "sawed though both are off: " + count(h, Blocks.OAK_LOG));
            chop(h, new BlockPos(4, 3, 4), axe(h, false), false, true, false);
            h.runAfterDelay(60, () -> {
                check(h, count(h, Blocks.OAK_LOG) == 2, "a plain axe sawed: " + count(h, Blocks.OAK_LOG));
                h.succeed();
            });
        });
    }

    private static void fells(GameTestHelper h, boolean enchanted) {
        tree(h, 4, 4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        chop(h, new BlockPos(4, 2, 4), axe(h, enchanted), false, enchanted, !enchanted);
        h.runAfterDelay(100, () -> {
            check(h, count(h, Blocks.OAK_LOG) == 0, "logs left: " + count(h, Blocks.OAK_LOG));
            check(h, count(h, Blocks.OAK_LEAVES) == 0, "leaves left: " + count(h, Blocks.OAK_LEAVES));
            h.assertItemEntityCountIs(Items.OAK_LOG, new BlockPos(4, 2, 4), 8, 4);
            h.succeed();
        });
    }

    private static void sneak(GameTestHelper h) {
        tree(h, 4, 4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        chop(h, new BlockPos(4, 2, 4), axe(h, false), true, false, true);
        h.runAfterDelay(60, () -> {
            check(h, count(h, Blocks.OAK_LOG) == 3, "sneaking took more than one: " + count(h, Blocks.OAK_LOG));
            h.succeed();
        });
    }

    /** Logs under leaves someone placed. */
    private static void building(GameTestHelper h) {
        tree(h, 4, 4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        for (BlockPos pos : BlockPos.betweenClosed(3, 4, 3, 5, 6, 5)) {
            var state = h.getBlockState(pos);
            if (state.is(Blocks.OAK_LEAVES)) h.setBlock(pos, state.setValue(LeavesBlock.PERSISTENT, true));
        }
        chop(h, new BlockPos(4, 2, 4), axe(h, false), false, false, true);
        h.runAfterDelay(60, () -> {
            check(h, count(h, Blocks.OAK_LOG) == 3, "took a building down: " + count(h, Blocks.OAK_LOG));
            h.succeed();
        });
    }

    private static void high(GameTestHelper h) {
        tree(h, 4, 4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        chop(h, new BlockPos(4, 4, 4), axe(h, false), false, false, true);
        h.runAfterDelay(100, () -> {
            check(h, count(h, Blocks.OAK_LOG) == 2, "the stump should stay: " + count(h, Blocks.OAK_LOG));
            h.succeed();
        });
    }

    /** Two trees with their logs touching at the top. */
    private static void neighbours(GameTestHelper h) {
        tree(h, 2, 4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        tree(h, 6, 4, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        for (int x = 3; x <= 5; x++) h.setBlock(new BlockPos(x, 5, 4), Blocks.OAK_LOG);
        chop(h, new BlockPos(2, 2, 4), axe(h, false), false, false, true);
        h.runAfterDelay(100, () -> {
            for (int y = 2; y <= 5; y++) {
                check(h, h.getBlockState(new BlockPos(2, y, 4)).isAir(), "the cut tree stands at " + y);
                check(h, h.getBlockState(new BlockPos(6, y, 4)).is(Blocks.OAK_LOG), "the other tree lost its log at " + y);
            }
            check(h, h.getBlockState(new BlockPos(7, 5, 4)).is(Blocks.OAK_LEAVES), "the other tree lost its leaves");
            h.succeed();
        });
    }

    /** Two mangroves over one tangle of roots. */
    private static void mangrove(GameTestHelper h) {
        for (int x : new int[]{2, 7}) {
            tree(h, x, 4, Blocks.MANGROVE_LOG, Blocks.MANGROVE_LEAVES);
            h.setBlock(new BlockPos(x, 2, 4), Blocks.MANGROVE_ROOTS);
        }
        for (int x = 1; x <= 8; x++) h.setBlock(new BlockPos(x, 1, 4), Blocks.MANGROVE_ROOTS);
        chop(h, new BlockPos(2, 4, 4), axe(h, false), false, false, true);
        h.runAfterDelay(80, () -> {
            check(h, count(h, Blocks.MANGROVE_ROOTS) == 10, "roots went while the stump stands: " + count(h, Blocks.MANGROVE_ROOTS));
            // a stump has no leaves of its own, so the rest is plain work
            tree(h, 2, 4, Blocks.MANGROVE_LOG, Blocks.MANGROVE_LEAVES);
            h.setBlock(new BlockPos(2, 2, 4), Blocks.MANGROVE_ROOTS);
            h.setBlock(new BlockPos(2, 1, 4), Blocks.MANGROVE_ROOTS);
            chop(h, new BlockPos(2, 3, 4), axe(h, false), false, false, true);
            h.runAfterDelay(100, () -> {
                for (int x = 1; x <= 3; x++) check(h, h.getBlockState(new BlockPos(x, 1, 4)).isAir(), "a root is left at " + x);
                for (int x = 6; x <= 8; x++) check(h, h.getBlockState(new BlockPos(x, 1, 4)).is(Blocks.MANGROVE_ROOTS), "the other tree lost its root at " + x);
                check(h, count(h, Blocks.MANGROVE_LOG) == 3, "the other tree's logs: " + count(h, Blocks.MANGROVE_LOG));
                h.succeed();
            });
        });
    }

    private static void wear(GameTestHelper h) {
        tree(h, 2, 2, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        tree(h, 6, 6, Blocks.OAK_LOG, Blocks.OAK_LEAVES);
        ItemStack axe = axe(h, false), worn = axe(h, false);
        chop(h, new BlockPos(2, 2, 2), axe, false, false, true);
        check(h, axe.getDamageValue() == 4, "four logs should cost four: " + axe.getDamageValue());
        worn.setDamageValue(worn.getMaxDamage() - 2);
        chop(h, new BlockPos(6, 2, 6), worn, false, false, true);
        check(h, !worn.isEmpty() && worn.getDamageValue() == worn.getMaxDamage() - 1, "a tree broke the axe");
        h.succeed();
    }
}
