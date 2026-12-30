package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.metal.Alloy;
import net.minecraft.core.BlockPos;
import net.minecraft.gametest.framework.GameTestGenerator;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.gametest.framework.TestFunction;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Consumer;

@GameTestHolder(Bloodforge.MOD_ID)
public final class BloodforgeTests {
    private static final Map<String, Consumer<GameTestHelper>> TESTS = new LinkedHashMap<>();

    /** Ticks each test waits before it starts. */
    private static final int SETUP = 40;

    static {
        TESTS.put("loads", GameTestHelper::succeed);
        if (Feature.MOB_MELTING.available()) MeltingTests.add(TESTS);
        if (ModList.get().isLoaded("thaumaturge")) SealTests.add(TESTS);
        if (Feature.ACOLYTE_SEAL.available()) AcolyteTests.add(TESTS);
        if (Feature.GARDENER_SEAL.available()) GolemFarmingTests.add(TESTS);
        if (Feature.CHALK_CIRCLES.available() && Feature.PEDESTAL_STATION.available()) LineTests.add(TESTS);
        if (Feature.CONFESSION_CIRCLE.available() && Feature.TOLLING_HOUR.available()) RiteTests.add(TESTS);
        if (Feature.SLATE_LINE.available() && ModList.get().isLoaded("hephaestus_tools")) CastingTests.add(TESTS);
        if (Feature.EMPTY_SUIT.available() && Feature.ICHOR.available() && Feature.BURNER_BLAZE.available() && Feature.PURIFYING_PIPE.available()) ExtraTests.add(TESTS);
        if (Feature.TAINTED_LOAM.available() && Feature.DEMON_LOAM.available() && ModList.get().isLoaded("tarbound") && Feature.ALLOY_INLAYS.available() && Feature.VOTIVE_INFUSION.available()
                && Feature.BLOOD_CROPS.available() && Feature.AURA_CROPS.available()) LinkTests.add(TESTS);
        if (Alloy.PRIMORDIAL.available()) GearTests.add(TESTS);
        if (Feature.HAMMERS.available() && Alloy.PRIMORDIAL.available() && ModList.get().isLoaded("thaumaturge") && ModList.get().isLoaded("neovitae") && ModList.get().isLoaded("creativeengineering")) HammerTests.add(TESTS);
        if (Feature.HAMMER_DIGGING.available() && Alloy.PRIMORDIAL.available() && ModList.get().isLoaded("ftbultimine")) DigTests.add(TESTS);
        if (Feature.VEIN_BONUS.available() && ModList.get().isLoaded("lineshaft") && ModList.get().isLoaded("creativeengineering") && ModList.get().isLoaded("thaumaturge")) LoopTests.add(TESTS);
        if (Feature.SOULBOUND.available()) SoulboundTests.add(TESTS);
        if (Feature.ALTAR_GAUGE.available()) AltarGaugeTests.add(TESTS);
        if (Feature.LAST_LANTERN.available()) LanternTests.add(TESTS);
        if (Feature.LAST_LANTERN.available() && Feature.TAINTED_LOAM.available() && Feature.DEMON_LOAM.available() && Feature.BLOOD_CROPS.available() && Feature.AURA_CROPS.available()) AdvancementTests.add(TESTS);
        if (Alloy.PRIMORDIAL.available() && ModList.get().isLoaded("hephaestus_armory")) AlloyTests.add(TESTS);
        boolean allies = Alloy.PRIMORDIAL.available() && ModList.get().isLoaded("vanillabackport");
        if (allies && ModList.get().isLoaded("justhammers")) {
            GearTests.add(TESTS);
            HammerTests.add(TESTS);
        }
        if (allies && ModList.get().isLoaded("justhammers") && ModList.get().isLoaded("hephaestus_tools") && ModList.get().isLoaded("ftbultimine")) DigTests.add(TESTS);
        if (Feature.UMBRELLAS.available()) UmbrellaTests.add(TESTS);
        if (Feature.SOULBOUND.available()) SoulboundTests.add(TESTS);
        if (ModList.get().isLoaded("thaumaturge") && ModList.get().isLoaded("hephaestus_tools")) LoopTests.add(TESTS);
        SawTests.add(TESTS);
        if (Feature.HEPHAESTUS_FORGE.available()) ForgeTests.add(TESTS);
    }

    @GameTestGenerator
    public static Collection<TestFunction> tests() {
        String only = System.getProperty("bloodforge.tests.only", "*").replace("bloodforge:", "").replace("*", ".*");
        return TESTS.entrySet().stream().filter(test -> test.getKey().matches(only))
                .map(test -> new TestFunction("defaultBatch", Bloodforge.MOD_ID + "." + test.getKey(), Bloodforge.id("field").toString(), net.minecraft.world.level.block.Rotation.NONE, 1200, 0, true, false, 1, 1, true, h -> {
                    ground(h);
                    test.getValue().accept(h);
                })).toList();
    }

    /** The template starts at a test's second layer, so the soil under it is laid here. The corner is the structure block's. */
    private static void ground(GameTestHelper h) {
        for (BlockPos pos : BlockPos.betweenClosed(0, 0, 0, 11, 0, 11)) {
            if (pos.getX() + pos.getZ() > 0) h.setBlock(pos, Blocks.DIRT);
        }
    }
}
