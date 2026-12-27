package com.kragnoth.bloodforge;

import net.minecraft.resources.Identifier;
import net.neoforged.fml.common.Mod;

@Mod(Bloodforge.MOD_ID)
public class Bloodforge {
    public static final String MOD_ID = "bloodforge";

    public static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(MOD_ID, path);
    }
}
