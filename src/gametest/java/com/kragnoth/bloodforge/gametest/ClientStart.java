package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.CreativeModeInventoryScreen;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameRules;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.LevelSettings;
import net.minecraft.world.level.WorldDataConfiguration;
import net.minecraft.world.level.levelgen.WorldOptions;
import net.minecraft.world.level.levelgen.presets.WorldPresets;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;

/** Starts a world and hands over to {@link ClientShots}. With shots=start it only opens the inventory and quits, which works without any other mod. */
@EventBusSubscriber(modid = Bloodforge.MOD_ID, value = Dist.CLIENT)
final class ClientStart {
    private static final boolean ONLY = System.getProperty("bloodforge.shots.only", "").equals("start");
    private static boolean started;
    private static int wait = 20;

    private ClientStart() {}

    @SubscribeEvent
    static void tick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (!Boolean.getBoolean("bloodforge.shots")) return;
        if (!started) {
            if (mc.getOverlay() != null || mc.screen == null || wait-- > 0) return;
            started = true;
            wait = 60;
            mc.createWorldOpenFlows().createFreshLevel("shots-" + System.currentTimeMillis(),
                    new LevelSettings("shots", GameType.CREATIVE, false, Difficulty.PEACEFUL, true, new GameRules(), WorldDataConfiguration.DEFAULT),
                    new WorldOptions(1, false, false), registries -> registries.registryOrThrow(Registries.WORLD_PRESET).getOrThrow(WorldPresets.FLAT).createWorldDimensions(), mc.screen);
        } else if (mc.player != null && mc.level != null) {
            if (!ONLY) ClientShots.tick(mc);
            else if (wait-- == 30) mc.setScreen(new CreativeModeInventoryScreen(mc.player, mc.level.enabledFeatures(), true));
            else if (wait < 0) {
                System.out.println("[shots] started");
                Runtime.getRuntime().halt(0);
            }
        }
    }
}
