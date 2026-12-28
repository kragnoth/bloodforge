package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealFilterMode;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealType;
import com.leclowndu93150.thaumaturge.content.golem.ItemSealPlacer;
import com.leclowndu93150.thaumaturge.registry.TTGolemTraits;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

final class GolemFarming {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bloodforge.MOD_ID);
    private static final DeferredRegister<SealType> SEALS = DeferredRegister.create(SealType.REGISTRY_KEY, Bloodforge.MOD_ID);

    public static final DeferredItem<ItemSealPlacer> GARDENER = seal("gardener");
    public static final DeferredItem<ItemSealPlacer> BREEDER = seal("breeder");

    static {
        SEALS.register("gardener", () -> SealType.builder(GardenerBehavior::new).filter(9, SealFilterMode.PLAIN).area()
                .settings(FarmSettings.GARDENER).showSettings()
                .requires(TTGolemTraits.DEFT, TTGolemTraits.SMART).placer(GARDENER).build());
        SEALS.register("breeder", () -> SealType.builder(BreederBehavior::new).persistent(BreederBehavior.CODEC, BreederBehavior.class)
                .filter(9, SealFilterMode.PLAIN).area()
                .settings(FarmSettings.BREEDER).showSettings()
                .requires(TTGolemTraits.DEFT, TTGolemTraits.SMART).placer(BREEDER).build());
    }

    private GolemFarming() {}

    private static DeferredItem<ItemSealPlacer> seal(String name) {
        return ITEMS.registerItem("seal_" + name, props -> new ItemSealPlacer(Bloodforge.id(name), props));
    }

    static void register(IEventBus modBus) {
        ITEMS.register(modBus);
        SEALS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (!event.getTabKey().identifier().equals(Seals.THAUMATURGE_TAB)) return;
            if (Feature.GARDENER_SEAL.on()) event.accept(GARDENER.get());
            if (Feature.BREEDER_SEAL.on()) event.accept(BREEDER.get());
        });
    }
}
