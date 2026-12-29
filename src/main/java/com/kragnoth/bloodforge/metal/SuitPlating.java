package com.kragnoth.bloodforge.metal;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Alloy plates on Creative Arsenal's suits: a small bonus per piece, with the suit's look and set bonus untouched. */
public final class SuitPlating {
    public static final DataComponentType<Alloy> PLATING = DataComponentType.<Alloy>builder()
            .persistent(Alloy.CODEC).networkSynchronized(ByteBufCodecs.idMapper(i -> Alloy.values()[i], Alloy::ordinal)).build();

    private SuitPlating() {}

    public static void register(IEventBus modBus) {
        var components = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Bloodforge.MOD_ID);
        components.register("suit_plating", () -> PLATING);
        components.register(modBus);
        DeferredRegister<RecipeSerializer<?>> serializers = DeferredRegister.create(Registries.RECIPE_SERIALIZER, Bloodforge.MOD_ID);
        serializers.register("suit_plating", () -> PlatingRecipe.SERIALIZER);
        serializers.register(modBus);
        NeoForge.EVENT_BUS.addListener(SuitPlating::strengthen);
    }

    private static void strengthen(ItemAttributeModifierEvent event) {
        Alloy alloy = event.getItemStack().get(PLATING);
        var worn = event.getItemStack().get(DataComponents.EQUIPPABLE);
        if (alloy == null || worn == null || !Feature.SUIT_PLATING.on()) return;
        AlloyGear.bonus(event, alloy, worn.slot(), "suit_plating/");
    }
}
