package com.kragnoth.bloodforge.mixin;

import org.objectweb.asm.tree.ClassNode;
import org.spongepowered.asm.mixin.extensibility.IMixinConfigPlugin;
import org.spongepowered.asm.mixin.extensibility.IMixinInfo;

import java.util.List;
import java.util.Set;

/** Leaves out mixins into mods that aren't installed. */
public class BloodforgeMixins implements IMixinConfigPlugin {
    private static boolean present(String name) {
        return BloodforgeMixins.class.getClassLoader().getResource(name.replace('.', '/') + ".class") != null;
    }

    @Override
    public boolean shouldApplyMixin(String target, String mixin) {
        return present(target) && (!mixin.contains(".cultivar.") || present("com.kragnoth.cultivar.api.crop.PlantHolder"))
                && (!mixin.contains(".vanillabackport.") && !mixin.contains("Wrench") || present("com.blackgear.vanillabackport.common.level.items.spear.SpearItem"))
                && (!mixin.endsWith(".AraVitaeTileMixin") || present("com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation"));
    }

    @Override
    public void onLoad(String mixinPackage) {}

    @Override
    public String getRefMapperConfig() {
        return null;
    }

    @Override
    public void acceptTargets(Set<String> mine, Set<String> others) {}

    @Override
    public List<String> getMixins() {
        return null;
    }

    @Override
    public void preApply(String target, ClassNode node, String mixin, IMixinInfo info) {}

    @Override
    public void postApply(String target, ClassNode node, String mixin, IMixinInfo info) {}
}
