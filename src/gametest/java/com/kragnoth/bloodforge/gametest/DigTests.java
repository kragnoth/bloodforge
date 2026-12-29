package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.config.Feature;
import com.mojang.authlib.GameProfile;
import com.titammods.hephaestus_tools.materials.MaterialId;
import com.titammods.hephaestus_tools.tools.nbt.ToolStack;
import dev.ftb.mods.ftbultimine.FTBUltimine;
import dev.ftb.mods.ftbultimine.shape.ShapeRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ClientInformation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.function.Consumer;

/** One way of digging for both mods' hammers. */
final class DigTests {
    private static final BlockPos TOP = new BlockPos(5, 6, 5);


    private DigTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("hammer_dig_rules", DigTests::rules);
        tests.put("hammer_dig_wear", DigTests::wear);
        tests.put("hammer_dig_cost", DigTests::cost);
        tests.put("hammer_dig_ultimine", DigTests::ultimine);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static ItemStack just(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(name)));
    }

    private static ItemStack sledge() {
        MaterialId steel = MaterialId.of("hephaestus_tools", "netherite");
        return ToolStack.createTool(just("hephaestus_tools:sledge_hammer"), List.of(steel, steel, steel, steel));
    }

    private static Map<String, ItemStack> both() {
        return Map.of("just hammer", just("bloodforge:voidforged_hammer"), "sledge", sledge());
    }

    private static void slab(GameTestHelper h, Block block) {
        BlockPos.betweenClosed(1, 1, 1, 9, 6, 9).forEach(pos -> h.setBlock(pos, block));
    }

    private static int gone(GameTestHelper h) {
        int gone = 0;
        for (BlockPos pos : BlockPos.betweenClosed(1, 1, 1, 9, 6, 9)) if (h.getBlockState(pos).isAir()) gone++;
        return gone;
    }

    private static void dig(GameTestHelper h, ServerPlayer player, ItemStack stack) {
        player.gameMode.changeGameModeForPlayer(GameType.SURVIVAL);
        BlockPos at = h.absolutePos(TOP);
        player.snapTo(at.getX() + 0.5, at.getY() + 1, at.getZ() + 0.5, 0, 90);
        player.setItemInHand(InteractionHand.MAIN_HAND, stack);
        player.gameMode.destroyBlock(at);
    }

    private static FakePlayer digger(GameTestHelper h) {
        return new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "digger"));
    }

    private static void rules(GameTestHelper h) {
        both().forEach((name, stack) -> {
            check(h, !stack.isEmpty(), "no " + name);
            slab(h, Blocks.NETHERRACK);
            h.setBlock(TOP.east(), Blocks.FURNACE);
            h.setBlock(TOP.west(), Blocks.OBSIDIAN);
            h.setBlock(TOP.north(), Blocks.NETHER_QUARTZ_ORE);
            h.setBlock(TOP.south(), Blocks.DEEPSLATE_IRON_ORE);
            dig(h, digger(h), stack);
            check(h, h.getBlockState(TOP.east()).is(Blocks.FURNACE), name + " took the furnace");
            check(h, h.getBlockState(TOP.west()).is(Blocks.OBSIDIAN), name + " took obsidian along with netherrack");
            check(h, h.getBlockState(TOP.north()).isAir() && h.getBlockState(TOP.south()).isAir(), name + " left ore behind");
            check(h, gone(h) == 7, name + " dug " + gone(h));
            slab(h, Blocks.OBSIDIAN);
            dig(h, digger(h), stack);
            check(h, gone(h) == 9, name + " dug " + gone(h) + " obsidian");
            slab(h, Blocks.STONE);
            FakePlayer sneaking = digger(h);
            sneaking.setShiftKeyDown(true);
            sneaking.setPose(net.minecraft.world.entity.Pose.CROUCHING);
            dig(h, sneaking, stack);
            check(h, gone(h) == 1, name + " dug " + gone(h) + " while sneaking");
        });
        h.succeed();
    }

    private static void wear(GameTestHelper h) {
        ItemStack stack = just("bloodforge:voidforged_destructor_hammer");
        stack.setDamageValue(stack.getMaxDamage() - 10);
        slab(h, Blocks.STONE);
        dig(h, digger(h), stack);
        check(h, !stack.isEmpty() && stack.getMaxDamage() - stack.getDamageValue() == 1, "uses left: " + (stack.getMaxDamage() - stack.getDamageValue()));
        check(h, gone(h) == 9, "dug " + gone(h) + " with ten uses left");
        h.succeed();
    }

    /** The largest hammer, with the feature and without. The first digs only warm up. */
    private static void cost(GameTestHelper h) {
        long[] spent = new long[2];
        for (int i = 0; i < 60; i++) {
            boolean on = i % 2 == 0;
            Feature.HAMMER_DIGGING.set(on);
            slab(h, Blocks.STONE);
            FakePlayer player = digger(h);
            ItemStack stack = just("bloodforge:voidforged_destructor_hammer");
            long start = System.nanoTime();
            dig(h, player, stack);
            if (i >= 20) spent[on ? 1 : 0] += System.nanoTime() - start;
            check(h, gone(h) == 125, "dug " + gone(h));
        }
        Feature.HAMMER_DIGGING.set(true);
        System.out.printf("DIG COST 125 blocks: %.2f ms before, %.2f ms now%n", spent[0] / 20e6, spent[1] / 20e6);
        check(h, spent[1] / 20e6 < 25, "a swing takes " + spent[1] / 20e6 + " ms");
        h.succeed();
    }

    private static int ultimined(GameTestHelper h, ServerPlayer player, ItemStack stack) {
        slab(h, Blocks.STONE);
        player.getFoodData().setFoodLevel(20);
        dig(h, player, stack);
        return gone(h);
    }

    /** FTB Ultimine turns fake players away. This one is real but never joins, and what it is sent goes nowhere. */
    private static void ultimine(GameTestHelper h) {
        var profile = new GameProfile(UUID.randomUUID(), "ultiminer");
        ServerPlayer player = new ServerPlayer(h.getLevel().getServer(), h.getLevel(), profile, ClientInformation.createDefault());
        player.connection = new FakePlayer(h.getLevel(), profile).connection;
        var data = FTBUltimine.getInstance().getOrCreatePlayerData(player);
        data.setPressed(true);
        StringBuilder seen = new StringBuilder();
        boolean good = true, widened = false;
        Set<String> shapes = new HashSet<>();
        for (int i = 0; i < ShapeRegistry.getInstance(false).shapeCount(); i++) {
            data.setShapeIndex(i);
            if (!shapes.add(data.getCurrentShape().getName().getPath())) break;
            int plain = ultimined(h, player, just("minecraft:diamond_pickaxe"));
            seen.append("\n").append(data.getCurrentShape().getName().getPath()).append(": pickaxe ").append(plain);
            for (var tool : both().entrySet()) {
                Feature.HAMMER_DIGGING.set(false);
                int before = ultimined(h, player, tool.getValue().copy());
                Feature.HAMMER_DIGGING.set(true);
                int after = ultimined(h, player, tool.getValue().copy());
                seen.append(", ").append(tool.getKey()).append(' ').append(before).append(" before, ").append(after).append(" now");
                widened |= before > plain;
                good &= after == plain;
            }
        }
        good &= widened;
        data.setPressed(false);
        int alone = ultimined(h, player, just("bloodforge:voidforged_hammer"));
        seen.append(", key up ").append(alone);
        System.out.println("ULTIMINE " + seen);
        check(h, good && alone == 9, seen.toString());
        h.succeed();
    }
}
