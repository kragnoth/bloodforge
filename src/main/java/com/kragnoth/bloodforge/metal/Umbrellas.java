package com.kragnoth.bloodforge.metal;

import com.blackgear.vanillabackport.common.registries.items.ModDataComponents;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;

/** Umbrella spears: a rolled umbrella with a spearhead. Each has the numbers of its material's spear, but opens to block instead of charging. */
public final class Umbrellas {
    /** Vanilla Backport's spears, with its numbers. */
    public enum Tier {
        WOODEN(Lance.WOODEN), COPPER(Lance.COPPER), IRON(Lance.IRON), GOLDEN(Lance.GOLDEN), DIAMOND(Lance.DIAMOND), NETHERITE(Lance.NETHERITE);

        final Lance lance;

        Tier(Lance lance) {
            this.lance = lance;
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
        for (Tier tier : Tier.values()) plain.add(items.registerItem(tier.id() + "_umbrella", props -> new Umbrella(tier.lance, tier == Tier.NETHERITE ? props.fireResistant() : props)));
        for (Alloy alloy : Alloy.values()) {
            if (alloy.available()) alloyed.add(items.registerItem(alloy.id() + "_umbrella", props -> new Umbrella(Lance.of(alloy), Lance.props(alloy, props))));
        }
        if (Feature.WRENCHBRELLA.available()) wrench.add(Wrenchbrella.register(items));
        items.register(modBus);
        DeferredRegister<RecipeSerializer<?>> serializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Bloodforge.MOD_ID);
        serializers.register("remake", () -> RemakeRecipe.SERIALIZER);
        serializers.register(modBus);
        Drift.register();
        // it opens instead of charging
        modBus.addListener(EventPriority.LOWEST, (ModifyDefaultComponentsEvent event) -> event.modifyMatching(item -> item instanceof Umbrella,
                components -> components.remove(ModDataComponents.KINETIC_WEAPON.get())));
        NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> {
            if (event.getItemStack().is(Drift.UMBRELLAS)) {
                int at = Math.min(1, event.getToolTip().size());
                if (ModList.get().isLoaded("curios")) event.getToolTip().add(at, Component.translatable("tooltip.bloodforge.umbrella.belt").withStyle(ChatFormatting.GRAY));
                if (event.getItemStack().getItem() instanceof Umbrella) event.getToolTip().add(at, Component.translatable("tooltip.bloodforge.umbrella").withStyle(ChatFormatting.GRAY));
            }
            if (event.getItemStack().is(WRENCHBRELLAS)) event.getToolTip().add(Math.min(1, event.getToolTip().size()), Component.translatable("tooltip.bloodforge.wrenchbrella").withStyle(ChatFormatting.GRAY));
        });
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (!event.getTabKey().location().equals(Bloodforge.id("bloodforge"))) return;
            if (Feature.UMBRELLAS.on()) plain.forEach(event::accept);
            if (Feature.UMBRELLAS.on() && Feature.ALLOY_GEAR.on() && Feature.ALLOYS.on()) alloyed.forEach(event::accept);
            if (Feature.WRENCHBRELLA.on()) wrench.forEach(event::accept);
        });
    }
}
