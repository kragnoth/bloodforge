package com.kragnoth.bloodforge.metal;

import com.mojang.serialization.Codec;
import net.minecraft.util.StringRepresentable;
import net.neoforged.fml.ModList;

import java.util.List;
import java.util.Locale;

public enum Alloy implements StringRepresentable {
    BLOOD_STEEL(0xFF8E1B26, 1000, "neovitae"),
    SANGUINE_THAUMIUM(0xFF9A2E6B, 1000, "neovitae", "thaumaturge"),
    AURIC_THAUMIUM(0xFFE0B557, 1000, "thaumaturge"),
    VOIDFORGED(0xFF2E1B4E, 1600, "neovitae", "thaumaturge"),
    PRIMORDIAL(0xFFB8455F, 2000, "neovitae", "thaumaturge");

    public static final Codec<Alloy> CODEC = StringRepresentable.fromEnum(Alloy::values);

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

    /** Harder to make than netherite, and as strong. The others sit between diamond and netherite. */
    public boolean strong() {
        return this == VOIDFORGED || this == PRIMORDIAL;
    }

    @Override
    public String getSerializedName() {
        return id();
    }

    public String id() {
        return name().toLowerCase(Locale.ROOT);
    }
}
