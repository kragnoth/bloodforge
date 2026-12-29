package com.kragnoth.bloodforge.metal;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.ChatFormatting;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ToolMaterial;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingShieldBlockEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.UnaryOperator;

/** Umbrella spears: a rolled umbrella with a spearhead. Each has the numbers of its material's spear, but opens to block instead of charging. */
public final class Umbrellas {
    /** Vanilla's own spears, with vanilla's numbers. */
    public enum Tier {
        WOODEN(p -> p.spear(ToolMaterial.WOOD, 0.65F, 0.7F, 0.75F, 5, 14, 10, 5.1F, 15, 4.6F)),
        COPPER(p -> p.spear(ToolMaterial.COPPER, 0.85F, 0.82F, 0.65F, 4, 12, 8.25F, 5.1F, 12.5F, 4.6F)),
        IRON(p -> p.spear(ToolMaterial.IRON, 0.95F, 0.95F, 0.6F, 2.5F, 11, 6.75F, 5.1F, 11.25F, 4.6F)),
        GOLDEN(p -> p.spear(ToolMaterial.GOLD, 0.95F, 0.7F, 0.7F, 3.5F, 13, 8.5F, 5.1F, 13.75F, 4.6F)),
        DIAMOND(p -> p.spear(ToolMaterial.DIAMOND, 1.05F, 1.075F, 0.5F, 3, 10, 6.5F, 5.1F, 10, 4.6F)),
        NETHERITE(p -> p.spear(ToolMaterial.NETHERITE, 1.15F, 1.2F, 0.4F, 2.5F, 9, 5.5F, 5.1F, 8.75F, 4.6F).fireResistant());

        final UnaryOperator<Item.Properties> spear;

        Tier(UnaryOperator<Item.Properties> spear) {
            this.spear = spear;
        }

        public String id() {
            return name().toLowerCase(java.util.Locale.ROOT);
        }
    }

    private static final TagKey<Item> WRENCHBRELLAS = TagKey.create(Registries.ITEM, Bloodforge.id("wrenchbrellas"));

    private Umbrellas() {}

    public static void register(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        List<DeferredItem<? extends Item>> plain = new ArrayList<>(), alloyed = new ArrayList<>(), wrench = new ArrayList<>();
        for (Tier tier : Tier.values()) plain.add(items.registerItem(tier.id() + "_umbrella", props -> new Umbrella(tier.spear.apply(props))));
        for (Alloy alloy : Alloy.values()) {
            if (alloy.available()) alloyed.add(items.registerItem(alloy.id() + "_umbrella", props -> new Umbrella(AlloyGear.spear(alloy, props))));
        }
        if (Feature.WRENCHBRELLA.available()) wrench.add(Wrenchbrella.register(items));
        items.register(modBus);
        Drift.register();
        // last, as Creative Arsenal knows spears by their charge
        modBus.addListener(EventPriority.LOWEST, (ModifyDefaultComponentsEvent event) -> event.modifyMatching((item, components) -> item instanceof Umbrella,
                (components, context, item) -> components.set(DataComponents.KINETIC_WEAPON, null)));
        NeoForge.EVENT_BUS.addListener((LivingShieldBlockEvent event) -> {
            // raised to be thrown it is still rolled up
            if (event.getEntity().getUseItem().getItem() instanceof Umbrella && !Umbrella.raised(event.getEntity())) event.setBlocked(false);
        });
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> {
            if (event.getItemStack().is(Drift.UMBRELLAS)) {
                int at = Math.min(1, event.getToolTip().size());
                if (ModList.get().isLoaded("curios")) event.getToolTip().add(at, Component.translatable("tooltip.bloodforge.umbrella.belt").withStyle(ChatFormatting.GRAY));
                if (event.getItemStack().getItem() instanceof Umbrella) event.getToolTip().add(at, Component.translatable("tooltip.bloodforge.umbrella").withStyle(ChatFormatting.GRAY));
            }
            if (event.getItemStack().is(WRENCHBRELLAS)) event.getToolTip().add(Math.min(1, event.getToolTip().size()), Component.translatable("tooltip.bloodforge.wrenchbrella").withStyle(ChatFormatting.GRAY));
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (!event.getTabKey().identifier().equals(Bloodforge.id("bloodforge"))) return;
            if (Feature.UMBRELLAS.on()) plain.forEach(event::accept);
            if (Feature.UMBRELLAS.on() && Feature.ALLOY_GEAR.on() && Feature.ALLOYS.on()) alloyed.forEach(event::accept);
            if (Feature.WRENCHBRELLA.on()) wrench.forEach(event::accept);
        });
    }
}
