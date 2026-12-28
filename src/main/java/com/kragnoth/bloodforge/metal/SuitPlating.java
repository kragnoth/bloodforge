package com.kragnoth.bloodforge.metal;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.Equipable;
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
        serializers.register("suit_plating", () -> PlatingRecipe.Serializer.INSTANCE);
        serializers.register(modBus);
        NeoForge.EVENT_BUS.addListener(SuitPlating::strengthen);
    }

    private static void strengthen(ItemAttributeModifierEvent event) {
        Alloy alloy = event.getItemStack().get(PLATING);
        var worn = Equipable.get(event.getItemStack());
        if (alloy == null || worn == null || !Feature.SUIT_PLATING.on()) return;
        String attribute = switch (alloy) {
            case BLOOD_STEEL -> "minecraft:generic.attack_damage";
            case SANGUINE_THAUMIUM -> "neovitae:sigil_cost_reduction";
            case AURIC_THAUMIUM -> "thaumaturge:vis_discount";
            case VOIDFORGED -> "minecraft:generic.armor_toughness";
            case PRIMORDIAL -> "minecraft:generic.max_health";
        };
        double amount = switch (alloy) {
            case BLOOD_STEEL -> 0.25;
            case SANGUINE_THAUMIUM -> 3;
            case AURIC_THAUMIUM -> 0.02;
            case VOIDFORGED -> 0.5;
            case PRIMORDIAL -> 1;
        };
        BuiltInRegistries.ATTRIBUTE.getHolder(ResourceLocation.parse(attribute)).ifPresent(holder -> event.addModifier(holder,
                new AttributeModifier(Bloodforge.id("suit_plating/" + worn.getEquipmentSlot().getName()), amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.bySlot(worn.getEquipmentSlot())));
    }
}
