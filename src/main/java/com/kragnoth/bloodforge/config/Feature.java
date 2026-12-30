package com.kragnoth.bloodforge.config;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.ModConfigSpec;

import java.util.List;
import java.util.Locale;

public enum Feature implements StringRepresentable {
    MOB_MELTING("Mobs melted in a Hephaestus smeltery give Essentia Vitae.", "hephaestus", "neovitae"),
    ALLOYS("Five alloys of the linked mods' metals, cast into tool parts and armour platings.", "hephaestus"),
    GOLEM_HARVEST("The Harvest seal works Cog & Cultivar crops on farmland and trellises.", "thaumaturge", "cultivar"),
    GARDENER_SEAL("The Gardener seal: golems weed, fertilize and plant Cog & Cultivar crops.", "thaumaturge", "cultivar"),
    BREEDER_SEAL("The Breeder seal: golems run Assayers, Trial Beds and breeding Planter Beds.", "thaumaturge", "cultivar"),
    ACOLYTE_SEAL("The Acolyte seal: golems serve blood altars.", "neovitae", "thaumaturge"),
    CHALK_CIRCLES("A chalk circle drawn over a belt or depot is a step in Create's assembly lines.", "create", "neovitae"),
    HELLFIRE_GATE("A Hellfire Forge above a belt or depot is a step in Create's assembly lines.", "create", "neovitae"),
    PEDESTAL_STATION("An arcane pedestal beside a belt or depot is a step in Create's assembly lines.", "create", "thaumaturge"),
    HEPHAESTUS_FORGE("A Forbidden & Arcanus Hephaestus Forge above a belt or depot is a step in Create's assembly lines. It needs no floor there.", "create", "forbidden_arcanus"),
    SPOUT_CASTING("Spouts cast smeltery metals into moulds on depots, and fill casting tables and basins.", "create", "hephaestus"),
    BLOOD_QUENCHING("Blood from a spout sets a cooling cast at once, and hardens tool parts.", "create", "hephaestus", "neovitae"),
    SLATE_LINE("NeoVitae's first three tabulae made from seared stone on an assembly line.", "create", "hephaestus", "neovitae"),
    SANGUINE_INFUSION("A blood altar near an infusion matrix spends blood to stop its mishaps.", "neovitae", "thaumaturge"),
    CONFESSION_CIRCLE("Fight your shadow at a chalk circle to lose warp, a stage at a time.", "neovitae", "thaumaturge"),
    TOLLING_HOUR("Create's bells rung on a ritual's beat make it cheaper.", "create", "neovitae"),
    EMPTY_SUIT("Fight an Arsenal suit at a chalk circle to seat a Spiritus aspect in it.", "neovitae", "creative_arsenal"),
    ELDRITCH_WING("A key that opens Outer Lands rooms in the Endless Dungeon.", "neovitae", "thaumaturge"),
    ALTAR_GAUGE("Create's goggles read a blood altar, and Display Links show its blood and crafting progress.", "create", "neovitae"),
    BURNER_BLAZE("Molten blaze superheats Blaze Burners.", "create", "hephaestus"),
    PURIFYING_PIPE("Purifying fluid from an open pipe eases temporary warp.", "create", "thaumaturge"),
    ICHOR("Blood distills into Ichor, a fuel for the diesel engine.", "creativeengineering", "neovitae"),
    SUIT_PLATING("Alloy plates strengthen Arsenal suits at a smithing table.", "creative_arsenal", "hephaestus"),
    ALLOY_ROUNDS("Alloy-tipped rounds for Arsenal guns.", "creative_arsenal", "hephaestus", "neovitae"),
    TAINTED_LOAM("Blightworks loam that raises tainted creatures.", "blightworks", "thaumaturge"),
    DEMON_LOAM("Blightworks loam that raises NeoVitae's Daemonia.", "blightworks", "neovitae"),
    BLOOD_ARBOR("A Grinder Head fitting that turns kills into altar blood.", "blightworks", "neovitae"),
    RITUAL_GEARS("Lineshaft's glyph rings make a ritual cheaper.", "lineshaft", "neovitae"),
    ALLOY_FORGING("The alloys in Lineshaft's Trip Hammer and Casting Vat.", "lineshaft", "hephaestus"),
    ALLOY_INLAYS("Alloy plates as Hallmarked inlays.", "hallmarked", "hephaestus"),
    BLOOD_CROPS("Blood as fertilizer, and a crop that yields Spiritus.", "cultivar", "neovitae"),
    AURA_CROPS("A crop rich in essentia.", "cultivar", "thaumaturge"),
    WARP_BUGS("More bugs on your screen for each stage of warp.", "creepycrawlies", "thaumaturge"),
    SEEP_FILLER("Tarbound's Weeping Seep makes cheap materials of the linked mods.", "tarbound"),
    VOTIVE_INFUSION("Tarbound's Votive Skulls and racks steady infusions.", "tarbound", "thaumaturge"),
    ALLOY_GEAR("Swords, tools and armour of the alloys, made at a crafting table.", "hephaestus"),
    UMBRELLAS("Umbrella spears: vanilla's materials and the alloys. Each fights like its material's spear."),
    WRENCHBRELLA("An umbrella spear that turns around into a wrench for Create.", "create"),
    HAMMERS("Just Hammers' hammers in copper, blister steel, thaumium, void metal, sentient metal and the alloys. Each metal needs its own mods.", "justhammers"),
    HAMMER_DIGGING("Just Hammers' hammers and Hephaestus's area tools dig by the same rules, and don't widen FTB Ultimine's shapes.", "justhammers", "hephaestus_tools"),
    MELT_BY_HARM("Mobs in a Hephaestus smeltery melt into as much as the health they lose. Without it armour and Resistance multiply what they give.", "hephaestus"),
    VEIN_BONUS("Hephaestus's Motherlode mastery gives no bonus ore to a tool with Silk Touch, which could mine the same ore over and over.", "hephaestus_tools"),
    SOULBOUND("Forbidden & Arcanus's soulbound items come back once after a death, and stay with you if something prevents the death.", "forbidden_arcanus"),
    LAST_LANTERN("The Last Lantern, built through all six mods.", "hephaestus", "create", "creativeengineering", "creative_arsenal", "neovitae", "thaumaturge"),
    HELD_LANTERN("Amendments holds the Last Lantern up in 3D, like its other lanterns. Takes a restart.", "hephaestus", "create", "creativeengineering", "creative_arsenal", "neovitae", "thaumaturge", "amendments"),
    SAW_ENCHANTMENT(false, "The Sawing enchantment turns up in loot. An axe with it takes a whole tree down like Create's saw, mangrove roots too. Sneak to cut one block. Loot follows after a restart or /reload."),
    SAW_AXES(false, "Every axe takes a whole tree down like Create's saw, mangrove roots too, without any enchantment. Sneak to cut one block.");

    public static final Codec<Feature> CODEC = StringRepresentable.fromEnum(Feature::values);
    public static final ModConfigSpec SPEC;

    static {
        var builder = new ModConfigSpec.Builder();
        builder.comment("Each feature on its own. One whose mods are missing stays off whatever is set here.",
                "Recipes and research follow after a restart or /reload.").push("features");
        for (Feature feature : values()) {
            feature.enabled = (feature.mods.isEmpty() ? builder.comment(feature.about) : builder.comment(feature.about, "Needs: " + String.join(", ", feature.mods)))
                    .translation("bloodforge.configuration." + feature.getSerializedName())
                    .define(feature.getSerializedName(), feature.byDefault);
        }
        builder.pop();
        SPEC = builder.build();
    }

    private final boolean byDefault;
    private final String about;
    private final List<String> mods;
    private ModConfigSpec.BooleanValue enabled;

    Feature(String about, String... mods) {
        this(true, about, mods);
    }

    Feature(boolean byDefault, String about, String... mods) {
        this.byDefault = byDefault;
        this.about = about;
        this.mods = List.of(mods);
    }

    public boolean available() {
        return mods.stream().allMatch(ModList.get()::isLoaded);
    }

    public boolean on() {
        return available() && (SPEC.isLoaded() ? enabled.get() : enabled.getDefault());
    }

    public void set(boolean on) {
        enabled.set(on);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
