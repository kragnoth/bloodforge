package com.kragnoth.bloodforge.metal;

import net.neoforged.fml.ModList;

import java.util.List;
import java.util.Locale;

public enum Alloy {
    BLOOD_STEEL(0xFF8E1B26, 1000, "neovitae"),
    SANGUINE_THAUMIUM(0xFF9A2E6B, 1000, "neovitae", "thaumaturge"),
    AURIC_THAUMIUM(0xFFE0B557, 1000, "thaumaturge"),
    VOIDFORGED(0xFF2E1B4E, 1600, "neovitae", "thaumaturge"),
    PRIMORDIAL(0xFFB8455F, 2000, "neovitae", "thaumaturge");

    public final int color;
    public final int temperature;
    private final List<String> mods;

    Alloy(int color, int temperature, String... mods) {
        this.color = color;
        this.temperature = temperature;
        this.mods = List.of(mods);
    }

    public boolean available() {
        return ModList.get().isLoaded("hephaestus") && mods.stream().allMatch(ModList.get()::isLoaded);
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
