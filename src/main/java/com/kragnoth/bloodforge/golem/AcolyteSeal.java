package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealFilterMode;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealType;
import com.leclowndu93150.thaumaturge.content.golem.ItemSealPlacer;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

final class AcolyteSeal {
    private AcolyteSeal() {}

    static void register(IEventBus modBus) {
        var items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        var seals = DeferredRegister.create(SealType.REGISTRY_KEY, Bloodforge.MOD_ID);
        var placer = items.registerItem("seal_acolyte", props -> new ItemSealPlacer(Bloodforge.id("acolyte"), props));
        seals.register("acolyte", () -> SealType.builder(AcolyteBehavior::new).filter(9, SealFilterMode.WHITELIST_WITH_LIMITS).area()
                .requires(TTGolemTraits.DEFT, TTGolemTraits.SMART).placer(placer).build());
        items.register(modBus);
        seals.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().identifier().equals(Seals.THAUMATURGE_TAB) && Feature.ACOLYTE_SEAL.on()) event.accept(placer.get());
        });
    }
}
