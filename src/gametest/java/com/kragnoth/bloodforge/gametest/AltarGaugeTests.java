package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.SignBlockEntity;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.storage.TagValueInput;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

final class AltarGaugeTests {
    private static final BlockPos ALTAR = new BlockPos(2, 1, 2);

    private AltarGaugeTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("altar_gauge_follows_a_craft", AltarGaugeTests::craft);
        tests.put("altar_gauge_names_what_is_missing", AltarGaugeTests::missing);
        tests.put("altar_gauge_fills_displays", AltarGaugeTests::displays);
        tests.put("altar_gauge_switches_off", AltarGaugeTests::switchedOff);
    }

    private static Block block(String id) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.parse(id));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static AraVitaeTile altar(GameTestHelper h, int blood, Item item) {
        h.setBlock(ALTAR, block("neovitae:ara_vitae"));
        var altar = h.getBlockEntity(ALTAR, AraVitaeTile.class);
        // The first look at the structure settles the altar's modifiers.
        for (int i = 0; i < 100; i++) AraVitaeTile.tick(h.getLevel(), altar.getBlockPos(), altar.getBlockState(), altar);
        altar.addSacrificeEV(blood, true);
        altar.inv.setStackInSlot(0, new ItemStack(item));
        return altar;
    }

    /** What the goggles would say, read from a copy that knows only what clients are sent. */
    private static String goggles(GameTestHelper h, AraVitaeTile altar) {
        var registries = h.getLevel().registryAccess();
        var seen = new AraVitaeTile(altar.getBlockPos(), altar.getBlockState());
        seen.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, registries, altar.getUpdateTag(registries)));
        List<Component> lines = new ArrayList<>();
        boolean shown = ((IHaveGoggleInformation) seen).addToGoggleTooltip(lines, false);
        check(h, shown != lines.isEmpty(), "shown: " + shown + " with " + lines.size() + " lines");
        StringBuilder text = new StringBuilder();
        lines.forEach(line -> describe(line, text));
        return text.toString();
    }

    private static void describe(Component part, StringBuilder text) {
        if (part.getContents() instanceof TranslatableContents words && words.getKey().startsWith("bloodforge.altar_gauge.")) {
            text.append('[').append(words.getKey().substring("bloodforge.altar_gauge.".length()));
            for (Object arg : words.getArgs()) text.append(' ').append(arg instanceof Component c ? c.getString() : arg);
            text.append(']');
        }
        part.getSiblings().forEach(sibling -> describe(sibling, text));
    }

    private static void has(GameTestHelper h, String text, String part) {
        check(h, text.contains(part), "no " + part + " in " + text);
    }

    private static void craft(GameTestHelper h) {
        var altar = altar(h, 0, Items.DIAMOND);
        String waiting = goggles(h, altar);
        has(h, waiting, "[tier 0]");
        has(h, waiting, "[blood 0 10,000]");
        has(h, waiting, "[crafting 0%]");
        has(h, waiting, "[missing_blood 2,000]");
        altar.addSacrificeEV(1500, true);
        has(h, goggles(h, altar), "[missing_blood 500]");
        boolean[] underway = {false};
        h.succeedWhen(() -> {
            String text = goggles(h, altar);
            if (!underway[0]) {
                check(h, altar.getProgress() >= 400, "progress: " + altar.getProgress());
                has(h, text, "[crafting " + altar.getProgress() / 20 + "%]");
                has(h, text, "[missing_blood");
                altar.addSacrificeEV(3000, true);
                check(h, !goggles(h, altar).contains("missing"), "still missing blood: " + goggles(h, altar));
                underway[0] = true;
            }
            check(h, !altar.inv.getStackInSlot(0).is(Items.DIAMOND), "not crafted yet: " + text);
            check(h, !text.contains("[crafting"), "crafting after the craft: " + text);
        });
    }

    private static void missing(GameTestHelper h) {
        var altar = altar(h, 5000, item("neovitae:tabula_rasa"));
        has(h, goggles(h, altar), "[missing_tier 1]");
        altar.inv.setStackInSlot(0, new ItemStack(Items.DIRT));
        has(h, goggles(h, altar), "[no_recipe");
        altar.inv.setStackInSlot(0, ItemStack.EMPTY);
        String empty = goggles(h, altar);
        has(h, empty, "[blood 5,000 10,000]");
        check(h, !empty.contains("missing") && !empty.contains("recipe") && !empty.contains("crafting"), "empty altar: " + empty);

        for (int x = -1; x <= 1; x++) {
            for (int z = -1; z <= 1; z++) {
                if (x != 0 || z != 0) h.setBlock(ALTAR.offset(x, -1, z), block("neovitae:rune_blank"));
            }
        }
        altar.inv.setStackInSlot(0, new ItemStack(item("neovitae:tabula_rasa")));
        h.succeedWhen(() -> {
            String text = goggles(h, altar);
            has(h, text, "[tier 1]");
            has(h, text, "[crafting");
        });
    }

    private static DisplayLinkBlockEntity link(GameTestHelper h, BlockPos sign) {
        h.setBlock(sign, Blocks.OAK_SIGN);
        h.setBlock(ALTAR.above(), block("create:display_link").defaultBlockState().setValue(BlockStateProperties.FACING, Direction.UP));
        var link = h.getBlockEntity(ALTAR.above(), DisplayLinkBlockEntity.class);
        link.target(h.absolutePos(sign));
        return link;
    }

    private static String shown(GameTestHelper h, DisplayLinkBlockEntity link, BlockPos sign, String source, int mode) {
        link.activeSource = DisplaySource.get(Identifier.fromNamespaceAndPath("bloodforge", source));
        link.getSourceConfig().putInt("Mode", mode);
        link.updateGatheredData();
        check(h, link.activeSource != null, source + " was dropped");
        return h.getBlockEntity(sign, SignBlockEntity.class).getFrontText().getMessage(0, false).getString();
    }

    private static void displays(GameTestHelper h) {
        BlockPos sign = ALTAR.offset(2, 0, 0);
        var altar = altar(h, 2500, Items.AIR);
        var link = link(h, sign);
        String amount = shown(h, link, sign, "altar_blood", 0), percent = shown(h, link, sign, "altar_blood", 1), bar = shown(h, link, sign, "altar_blood", 2);
        check(h, amount.equals("2,500 mB"), "amount: " + amount);
        check(h, percent.equals("25%"), "percentage: " + percent);
        check(h, bar.contains("\u2588") && bar.contains("\u2592"), "bar: " + bar);
        check(h, shown(h, link, sign, "altar_crafting", 0).equals("0%"), "idle: " + shown(h, link, sign, "altar_crafting", 0));
        altar.inv.setStackInSlot(0, new ItemStack(Items.DIAMOND));
        h.succeedWhen(() -> {
            check(h, altar.getProgress() >= 500, "progress: " + altar.getProgress());
            String now = shown(h, link, sign, "altar_crafting", 0);
            check(h, now.equals(altar.getProgress() / 20 + "%"), "crafting: " + now + " at " + altar.getProgress());
        });
    }

    private static void switchedOff(GameTestHelper h) {
        BlockPos sign = ALTAR.offset(2, 0, 0);
        var altar = altar(h, 2500, Items.DIAMOND);
        var link = link(h, sign);
        Feature.ALTAR_GAUGE.set(false);
        try {
            check(h, goggles(h, altar).isEmpty(), "goggles: " + goggles(h, altar));
            check(h, shown(h, link, sign, "altar_blood", 1).isEmpty(), "blood still shown");
            check(h, shown(h, link, sign, "altar_crafting", 0).isEmpty(), "progress still shown");
        } finally {
            Feature.ALTAR_GAUGE.set(true);
        }
        has(h, goggles(h, altar), "[blood 2,500 10,000]");
        check(h, shown(h, link, sign, "altar_blood", 1).equals("25%"), "blank after switching back on");
        h.succeed();
    }
}
