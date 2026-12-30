package com.kragnoth.bloodforge;

import com.kragnoth.bloodforge.client.AlloyClient;
import com.kragnoth.bloodforge.client.HammerClient;
import com.kragnoth.bloodforge.client.IchorClient;
import com.kragnoth.bloodforge.client.LanternClient;
import com.kragnoth.bloodforge.client.UmbrellaClient;
import com.kragnoth.bloodforge.config.Feature;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@Mod(value = Bloodforge.MOD_ID, dist = Dist.CLIENT)
public class BloodforgeClient {
    public BloodforgeClient(IEventBus modBus, ModContainer container) {
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        if (Feature.UMBRELLAS.available()) UmbrellaClient.register(modBus);
        if (Feature.HAMMERS.available() && ModList.get().isLoaded("neovitae")) HammerClient.register(modBus);
        if (Feature.ICHOR.available()) IchorClient.register(modBus);
        if (Feature.LAST_LANTERN.available()) LanternClient.register(modBus);
        if (ModList.get().isLoaded("hephaestus")) AlloyClient.register(modBus);
    }
}
