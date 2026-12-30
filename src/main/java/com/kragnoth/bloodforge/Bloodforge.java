package com.kragnoth.bloodforge;

import com.kragnoth.bloodforge.links.Garden;
import com.kragnoth.bloodforge.links.BloodArbor;
import com.kragnoth.bloodforge.links.Loams;
import com.kragnoth.bloodforge.casting.Quenching;
import com.kragnoth.bloodforge.casting.Slates;
import com.kragnoth.bloodforge.casting.SpoutCasting;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.config.FeatureCondition;
import com.kragnoth.bloodforge.fix.Soulbound;
import com.kragnoth.bloodforge.fuel.BurnerBlaze;
import com.kragnoth.bloodforge.fuel.Ichor;
import com.kragnoth.bloodforge.fuel.PurifyingPipe;
import com.kragnoth.bloodforge.gauge.AltarDisplaySource;
import com.kragnoth.bloodforge.golem.Seals;
import com.kragnoth.bloodforge.lantern.LastLantern;
import com.kragnoth.bloodforge.line.Stations;
import com.kragnoth.bloodforge.metal.AlloyGear;
import com.kragnoth.bloodforge.metal.AlloyRounds;
import com.kragnoth.bloodforge.metal.Alloys;
import com.kragnoth.bloodforge.metal.HammerDig;
import com.kragnoth.bloodforge.metal.Hammers;
import com.kragnoth.bloodforge.metal.Umbrellas;
import com.kragnoth.bloodforge.metal.SuitPlating;
import com.kragnoth.bloodforge.metal.Traits;
import com.kragnoth.bloodforge.rite.Confession;
import com.kragnoth.bloodforge.rite.EmptySuit;
import com.kragnoth.bloodforge.tree.Saw;
import com.kragnoth.bloodforge.wing.EldritchWing;
import net.minecraft.resources.Identifier;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.registries.NeoForgeRegistries;
import net.neoforged.neoforge.registries.RegisterEvent;

@Mod(Bloodforge.MOD_ID)
public class Bloodforge {
    public static final String MOD_ID = "bloodforge";

    public Bloodforge(IEventBus modBus, ModContainer container) {
        container.registerConfig(ModConfig.Type.COMMON, Feature.SPEC);
        modBus.addListener((RegisterEvent event) ->
                event.register(NeoForgeRegistries.Keys.CONDITION_CODECS, id("feature"), () -> FeatureCondition.CODEC));
        Deeds.register(modBus);
        Resting.register(modBus);
        Tab.register(modBus);
        if (ModList.get().isLoaded("thaumaturge")) {
            Seals.register(modBus);
        }
        if (ModList.get().isLoaded("hephaestus")) {
            Alloys.register(modBus);
            AlloyGear.register(modBus);
        }
        Umbrellas.register(modBus);
        Saw.register(modBus);
        if (Feature.SPOUT_CASTING.available()) {
            SpoutCasting.register(modBus);
            Quenching.register(modBus);
        }
        if (Feature.SLATE_LINE.available()) {
            Slates.register(modBus);
        }
        if (Feature.CONFESSION_CIRCLE.available()) {
            Confession.register();
        }
        if (Feature.EMPTY_SUIT.available()) {
            EmptySuit.register();
        }
        if (Feature.ELDRITCH_WING.available()) {
            EldritchWing.register(modBus);
        }
        if (Feature.BURNER_BLAZE.available()) {
            BurnerBlaze.register(modBus);
        }
        if (Feature.PURIFYING_PIPE.available()) {
            PurifyingPipe.register(modBus);
        }
        if (Feature.ICHOR.available()) {
            Ichor.register(modBus);
        }
        if (Feature.SUIT_PLATING.available()) {
            SuitPlating.register(modBus);
        }
        if (Feature.ALLOY_ROUNDS.available()) {
            AlloyRounds.register(modBus);
        }
        if (Feature.HAMMERS.available()) {
            Hammers.register(modBus);
        }
        if (Feature.HAMMER_DIGGING.available()) {
            HammerDig.register();
        }
        if (Feature.TAINTED_LOAM.available() || Feature.DEMON_LOAM.available()) {
            Loams.register(modBus);
        }
        if (Feature.BLOOD_ARBOR.available()) {
            BloodArbor.register(modBus);
        }
        if (Feature.BLOOD_CROPS.available() || Feature.AURA_CROPS.available()) {
            Garden.register(modBus);
        }
        if (Feature.LAST_LANTERN.available()) {
            LastLantern.register(modBus);
        }
        if (Feature.SOULBOUND.available()) {
            Soulbound.register();
        }
        if (ModList.get().isLoaded("hephaestus_tools")) {
            Traits.register(modBus);
        }
        if (ModList.get().isLoaded("create")) {
            Stations.register(modBus);
        }
        if (Feature.ALTAR_GAUGE.available()) {
            AltarDisplaySource.register(modBus);
        }
    }

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
