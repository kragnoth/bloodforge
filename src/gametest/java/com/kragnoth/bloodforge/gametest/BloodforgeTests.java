package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.metal.Alloy;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.FunctionGameTestInstance;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestData;
import net.minecraft.gametest.framework.TestEnvironmentDefinition;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.event.RegisterGameTestsEvent;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

@EventBusSubscriber(modid = Bloodforge.MOD_ID)
public final class BloodforgeTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    /** Ticks each test waits before it starts. */
    private static final int SETUP = 40;

    static {
        TESTS.put("loads", GameTestHelper::succeed);
        UmbrellaTests.add(TESTS);
        SawTests.add(TESTS);
        if (Feature.MOB_MELTING.available()) MeltingTests.add(TESTS);
        if (ModList.get().isLoaded("thaumaturge")) SealTests.add(TESTS);
        if (Feature.ACOLYTE_SEAL.available()) AcolyteTests.add(TESTS);
        if (Feature.GARDENER_SEAL.available()) GolemFarmingTests.add(TESTS);
        if (Feature.CHALK_CIRCLES.available() && Feature.PEDESTAL_STATION.available()) LineTests.add(TESTS);
        if (Feature.CONFESSION_CIRCLE.available() && Feature.TOLLING_HOUR.available()) RiteTests.add(TESTS);
        if (Feature.SLATE_LINE.available()) CastingTests.add(TESTS);
        if (Feature.EMPTY_SUIT.available() && Feature.ICHOR.available() && Feature.BURNER_BLAZE.available() && Feature.PURIFYING_PIPE.available()) ExtraTests.add(TESTS);
        if (Feature.BLOOD_ARBOR.available() && Feature.RITUAL_GEARS.available() && Feature.ALLOY_INLAYS.available() && Feature.VOTIVE_INFUSION.available()
                && Feature.BLOOD_CROPS.available() && Feature.AURA_CROPS.available()) LinkTests.add(TESTS);
        if (Alloy.PRIMORDIAL.available()) GearTests.add(TESTS);
        if (Feature.HAMMERS.available() && Alloy.PRIMORDIAL.available() && ModList.get().isLoaded("thaumaturge") && ModList.get().isLoaded("neovitae") && ModList.get().isLoaded("creativeengineering")) HammerTests.add(TESTS);
        if (Feature.HAMMER_DIGGING.available() && Alloy.PRIMORDIAL.available() && ModList.get().isLoaded("ftbultimine")) DigTests.add(TESTS);
        if (Feature.VEIN_BONUS.available() && ModList.get().isLoaded("lineshaft") && ModList.get().isLoaded("creativeengineering") && ModList.get().isLoaded("thaumaturge")) LoopTests.add(TESTS);
        if (Feature.SOULBOUND.available()) SoulboundTests.add(TESTS);
        if (Feature.ALTAR_GAUGE.available()) AltarGaugeTests.add(TESTS);
        if (Feature.LAST_LANTERN.available()) LanternTests.add(TESTS);
        if (Feature.LAST_LANTERN.available() && Feature.RITUAL_GEARS.available() && Feature.BLOOD_ARBOR.available() && Feature.AURA_CROPS.available()) AdvancementTests.add(TESTS);
        if (Alloy.PRIMORDIAL.available() && ModList.get().isLoaded("hephaestus_armory")) AlloyTests.add(TESTS);
    }

    @SubscribeEvent
    static void functions(RegisterEvent event) {
        TESTS.forEach((name, test) -> event.register(Registries.TEST_FUNCTION, Bloodforge.id(name), () -> h -> {
            // there are no players: mobs only move in chunks the test itself loads, so its structure has to cover where they stand.
            // It gets walls and a ceiling of barriers, so leave more than a player's reach
            for (BlockPos corner : List.of(BlockPos.ZERO, new BlockPos(9, 0, 9)))
                h.assertTrue(h.getLevel().isPositionEntityTicking(h.absolutePos(corner)), Component.literal("nothing moves here: the structure is too small, or SETUP too short"));
            test.accept(h);
        }));
    }

    @SubscribeEvent
    static void tests(RegisterGameTestsEvent event) {
        var env = event.registerEnvironment(Bloodforge.id("default"), new TestEnvironmentDefinition.AllOf(List.of()));
        TESTS.keySet().forEach(name -> event.registerTest(Bloodforge.id(name), new FunctionGameTestInstance(
                ResourceKey.create(Registries.TEST_FUNCTION, Bloodforge.id(name)),
                new TestData<>(env, name.startsWith("golem_") || name.startsWith("line_") || name.startsWith("lantern_") || name.startsWith("rite_") || name.startsWith("altar_") || name.startsWith("link_") || name.startsWith("hammer_") || name.startsWith("fight_") ? Bloodforge.id("field") : Bloodforge.id("room"), 1200, SETUP, true))));
    }
}
