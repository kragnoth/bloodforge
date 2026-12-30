package com.kragnoth.bloodforge.metal;

import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.common.item.NVMaterialsAndTiers;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.creativeengineering.registry.ModTiers;
import com.leclowndu93150.thaumaturge.content.equipment.TTMaterials;
import com.leclowndu93150.thaumaturge.registry.TTDataComponents;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.Items;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.DataComponents;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Unit;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import pro.mikey.justhammers.HammerItem;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.function.BooleanSupplier;
import java.util.function.Supplier;

/** Just Hammers' five sizes in more metals. Each takes its numbers from its own mod's tools. */
public final class Hammers {
    /** The sizes in Just Hammers' order, which also sets how long they last. */
    public enum Size {
        PLAIN("", 3, 1), IMPACT("impact_", 3, 3), REINFORCED("reinforced_", 5, 1), REINFORCED_IMPACT("reinforced_impact_", 5, 3), DESTRUCTOR("destructor_", 5, 5);

        private final String prefix;
        private final int width;
        private final int depth;

        Size(String prefix, int width, int depth) {
            this.prefix = prefix;
            this.width = width;
            this.depth = depth;
        }
    }

    public enum Metal {
        COPPER("minecraft", () -> Hammers.COPPER),
        BLISTER_STEEL("creativeengineering", () -> ModTiers.BLISTER_STEEL),
        THAUMIUM("thaumaturge", () -> TTMaterials.TOOL_THAUMIUM),
        VOID("thaumaturge", () -> TTMaterials.TOOL_VOID),
        SENTIENT("neovitae", () -> NVMaterialsAndTiers.SENTIENT),
        BLOOD_STEEL(Alloy.BLOOD_STEEL), SANGUINE_THAUMIUM(Alloy.SANGUINE_THAUMIUM), AURIC_THAUMIUM(Alloy.AURIC_THAUMIUM),
        VOIDFORGED(Alloy.VOIDFORGED), PRIMORDIAL(Alloy.PRIMORDIAL);

        private final boolean alloyed;
        private final BooleanSupplier present;
        private final Supplier<Tier> material;

        Metal(String mod, Supplier<Tier> material) {
            this.alloyed = false;
            this.present = () -> ModList.get().isLoaded(mod);
            this.material = material;
        }

        Metal(Alloy alloy) {
            this.alloyed = true;
            this.present = alloy::available;
            this.material = () -> AlloyGear.material(alloy);
        }

        public boolean available() {
            return present.getAsBoolean();
        }
    }

    /** 1.21.1 has no copper tools. These are the later ones' numbers. */
    static final Tier COPPER = new SimpleTier(BlockTags.INCORRECT_FOR_STONE_TOOL, 190, 5, 1, 13, () -> Ingredient.of(Items.COPPER_INGOT));
    private static final List<DeferredItem<HammerItem>> PLAIN = new ArrayList<>(), ALLOYED = new ArrayList<>();

    private Hammers() {}

    public static String name(Metal metal, Size size) {
        return metal.name().toLowerCase(Locale.ROOT) + "_" + size.prefix + "hammer";
    }

    public static void register(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        for (Size size : Size.values()) {
            for (Metal metal : Metal.values()) {
                if (!metal.available()) continue;
                DeferredItem<HammerItem> hammer = items.register(name(metal, size), () -> hammer(metal, size));
                (metal.alloyed ? ALLOYED : PLAIN).add(hammer);
                modBus.addListener((ModifyDefaultComponentsEvent event) -> event.modify(hammer, components -> equip(metal, components)));
            }
        }
        items.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (!event.getTabKey().location().getNamespace().equals("justhammers") || !Feature.HAMMERS.on()) return;
            PLAIN.forEach(event::accept);
            if (Feature.ALLOYS.on()) ALLOYED.forEach(event::accept);
        });
    }

    private static HammerItem hammer(Metal metal, Size size) {
        Tier material = metal.material.get();
        int level = size.ordinal() + 1;
        return switch (metal) {
            case VOID -> WithThaumaturge.hammer(material, size.width, size.depth, level);
            case SENTIENT -> WithNeoVitae.hammer(material, size.width, size.depth, level);
            default -> new HammerItem(material, size.width, size.depth, level);
        };
    }

    /** Just Hammers makes the properties itself, so what a metal adds comes after. */
    private static void equip(Metal metal, DataComponentPatch.Builder components) {
        switch (metal) {
            case VOID -> WithThaumaturge.equip(components);
            case SENTIENT -> WithNeoVitae.equip(components);
            case PRIMORDIAL -> components.set(DataComponents.FIRE_RESISTANT, Unit.INSTANCE);
            default -> {}
        }
    }

    // Java looks up a class returned as a HammerItem as soon as it loads the class around it, and these two need their own mod for that.
    private static final class WithThaumaturge {
        static void equip(DataComponentPatch.Builder components) {
            components.set(TTDataComponents.STACK_WARP.get(), 1);
        }

        static HammerItem hammer(Tier material, int width, int depth, int level) {
            return new VoidHammer(material, width, depth, level);
        }
    }

    private static final class WithNeoVitae {
        static void equip(DataComponentPatch.Builder components) {
            components.set(NVDataComponents.SPIRITUS_TYPE.get(), SpiritusType.RAW).set(NVDataComponents.SIGIL_ACTIVATED.get(), false);
        }

        static HammerItem hammer(Tier material, int width, int depth, int level) {
            return new SentientHammer(material, width, depth, level);
        }
    }
}
