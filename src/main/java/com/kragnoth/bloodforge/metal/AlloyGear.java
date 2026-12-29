package com.kragnoth.bloodforge.metal;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.equipment.ArmorMaterial;
import net.minecraft.world.item.equipment.ArmorType;
import net.minecraft.world.item.equipment.EquipmentAssets;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Plain tools, weapons and armour of the alloys, with the numbers their Hephaestus parts have. */
public final class AlloyGear {
    public static final List<String> TOOLS = List.of("sword", "pickaxe", "axe", "shovel", "spear");
    public static final List<ArmorType> ARMOR = List.of(ArmorType.HELMET, ArmorType.CHESTPLATE, ArmorType.LEGGINGS, ArmorType.BOOTS);
    private static final Map<ArmorType, Integer> DEFENSE = Map.of(ArmorType.HELMET, 3, ArmorType.CHESTPLATE, 8, ArmorType.LEGGINGS, 6, ArmorType.BOOTS, 3);
    private static final Map<Alloy, List<DeferredItem<? extends Item>>> WORN = new EnumMap<>(Alloy.class);

    private AlloyGear() {}

    /** Whatever carries the alloy's strike: its tools and hammers. */
    static TagKey<Item> tag(Alloy alloy) {
        return TagKey.create(Registries.ITEM, Bloodforge.id("gear/" + alloy.id()));
    }

    private static TagKey<Item> ingots(Alloy alloy) {
        return TagKey.create(Registries.ITEM, Identifier.fromNamespaceAndPath("c", "ingots/" + alloy.id()));
    }

    static ToolMaterial material(Alloy alloy) {
        return switch (alloy) {
            case BLOOD_STEEL -> tool(alloy, 1200, 8, 4, 14);
            case SANGUINE_THAUMIUM -> tool(alloy, 1200, 8.5F, 3.5F, 22);
            case AURIC_THAUMIUM -> tool(alloy, 1000, 9.5F, 3.5F, 25);
            case VOIDFORGED -> tool(alloy, 1700, 10, 4.5F, 13);
            case PRIMORDIAL -> tool(alloy, 2000, 10, 5, 18);
        };
    }

    private static ToolMaterial tool(Alloy alloy, int uses, float speed, float damage, int enchantability) {
        return new ToolMaterial(alloy.strong() ? BlockTags.INCORRECT_FOR_NETHERITE_TOOL : BlockTags.INCORRECT_FOR_DIAMOND_TOOL, uses, speed, damage, enchantability, ingots(alloy));
    }

    private static ArmorMaterial armor(Alloy alloy) {
        int wear = switch (alloy) {
            case BLOOD_STEEL, SANGUINE_THAUMIUM -> 30;
            case AURIC_THAUMIUM -> 28;
            case VOIDFORGED -> 36;
            case PRIMORDIAL -> 40;
        };
        return new ArmorMaterial(wear, DEFENSE, material(alloy).enchantmentValue(), alloy.strong() ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_IRON,
                alloy.strong() ? 3 : 2, alloy.strong() ? 0.1F : 0, ingots(alloy),
                ResourceKey.create(EquipmentAssets.ROOT_ID, Bloodforge.id(alloy.id())));
    }

    public static void register(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        List<DeferredItem<? extends Item>> all = new ArrayList<>();
        for (Alloy alloy : Alloy.values()) {
            if (!alloy.available()) continue;
            String name = alloy.id() + "_";
            ToolMaterial material = material(alloy);
            all.add(items.registerItem(name + "sword", props -> new Item(tough(alloy, props).sword(material, 3, -2.4F))));
            all.add(items.registerItem(name + "pickaxe", props -> new Item(tough(alloy, props).pickaxe(material, 1, -2.8F))));
            all.add(items.registerItem(name + "axe", props -> new AxeItem(material, 5, -3, tough(alloy, props))));
            all.add(items.registerItem(name + "shovel", props -> new ShovelItem(material, 1.5F, -3, tough(alloy, props))));
            all.add(items.registerItem(name + "spear", props -> new Item(spear(alloy, props))));
            List<DeferredItem<? extends Item>> worn = new ArrayList<>();
            for (ArmorType type : ARMOR) worn.add(items.registerItem(name + type.getName(), props -> new Item(tough(alloy, props).humanoidArmor(armor(alloy), type))));
            WORN.put(alloy, worn);
            all.addAll(worn);
        }
        items.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().identifier().equals(Bloodforge.id("bloodforge")) && Feature.ALLOY_GEAR.on() && Feature.ALLOYS.on()) all.forEach(event::accept);
        });
        AlloyStrikes.register();
        NeoForge.EVENT_BUS.addListener(AlloyGear::strengthen);
        NeoForge.EVENT_BUS.addListener(AlloyGear::describe);
    }

    /** As fast and as good a lance as a diamond spear, or a netherite one for the two strong alloys. */
    static Item.Properties spear(Alloy alloy, Item.Properties props) {
        return alloy.strong() ? tough(alloy, props).spear(material(alloy), 1.15F, 1.2F, 0.4F, 2.5F, 9, 5.5F, 5.1F, 8.75F, 4.6F)
                : tough(alloy, props).spear(material(alloy), 1.05F, 1.075F, 0.5F, 3, 10, 6.5F, 5.1F, 10, 4.6F);
    }

    private static Item.Properties tough(Alloy alloy, Item.Properties props) {
        return alloy == Alloy.PRIMORDIAL ? props.fireResistant() : props;
    }

    private static void strengthen(ItemAttributeModifierEvent event) {
        if (!Feature.ALLOY_GEAR.on()) return;
        WORN.forEach((alloy, pieces) -> {
            for (int i = 0; i < pieces.size(); i++) {
                if (event.getItemStack().is(pieces.get(i).get())) bonus(event, alloy, ARMOR.get(i).getSlot(), "alloy_armor/");
            }
        });
    }

    private static void describe(ItemTooltipEvent event) {
        if (!Feature.ALLOY_GEAR.on()) return;
        for (Alloy alloy : Alloy.values()) {
            if (event.getItemStack().is(tag(alloy))) {
                event.getToolTip().add(Math.min(1, event.getToolTip().size()), Component.translatable(
                        "tooltip.bloodforge." + (alloy == Alloy.PRIMORDIAL ? "gear." : "round.") + alloy.id()).withStyle(ChatFormatting.GRAY));
            }
        }
    }

    /** The small bonus a worn piece of the alloy gives. */
    static void bonus(ItemAttributeModifierEvent event, Alloy alloy, EquipmentSlot slot, String id) {
        String attribute = switch (alloy) {
            case BLOOD_STEEL -> "minecraft:attack_damage";
            case SANGUINE_THAUMIUM -> "neovitae:sigil_cost_reduction";
            case AURIC_THAUMIUM -> "thaumaturge:vis_discount";
            case VOIDFORGED -> "minecraft:armor_toughness";
            case PRIMORDIAL -> "minecraft:max_health";
        };
        double amount = switch (alloy) {
            case BLOOD_STEEL -> 0.25;
            case SANGUINE_THAUMIUM -> 3;
            case AURIC_THAUMIUM -> 0.02;
            case VOIDFORGED -> 0.5;
            case PRIMORDIAL -> 1;
        };
        BuiltInRegistries.ATTRIBUTE.get(Identifier.parse(attribute)).ifPresent(holder -> event.addModifier(holder,
                new AttributeModifier(Bloodforge.id(id + slot.getName()), amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.bySlot(slot)));
    }
}
