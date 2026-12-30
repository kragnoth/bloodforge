package com.kragnoth.bloodforge.metal;

import com.blackgear.vanillabackport.common.level.items.spear.SpearItem;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.item.ArmorItem;
import net.minecraft.world.item.ArmorMaterial;
import net.minecraft.world.item.AxeItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ShovelItem;
import net.minecraft.world.item.PickaxeItem;
import net.minecraft.world.item.SwordItem;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.crafting.Ingredient;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.common.SimpleTier;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/** Plain tools, weapons and armour of the alloys, with the numbers their Hephaestus parts have. */
public final class AlloyGear {
    public static final List<String> TOOLS = List.of("sword", "pickaxe", "axe", "shovel", "spear");
    public static final List<ArmorItem.Type> ARMOR = List.of(ArmorItem.Type.HELMET, ArmorItem.Type.CHESTPLATE, ArmorItem.Type.LEGGINGS, ArmorItem.Type.BOOTS);
    private static final Map<ArmorItem.Type, Integer> DEFENSE = Map.of(ArmorItem.Type.HELMET, 3, ArmorItem.Type.CHESTPLATE, 8, ArmorItem.Type.LEGGINGS, 6, ArmorItem.Type.BOOTS, 3);
    private static final Map<Alloy, List<DeferredItem<? extends Item>>> WORN = new EnumMap<>(Alloy.class);

    private AlloyGear() {}

    /** Whatever carries the alloy's strike: its tools and hammers. */
    static TagKey<Item> tag(Alloy alloy) {
        return TagKey.create(Registries.ITEM, Bloodforge.id("gear/" + alloy.id()));
    }

    private static TagKey<Item> ingots(Alloy alloy) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "ingots/" + alloy.id()));
    }

    static Tier material(Alloy alloy) {
        return switch (alloy) {
            case BLOOD_STEEL -> tool(alloy, 1200, 8, 4, 14);
            case SANGUINE_THAUMIUM -> tool(alloy, 1200, 8.5F, 3.5F, 22);
            case AURIC_THAUMIUM -> tool(alloy, 1000, 9.5F, 3.5F, 25);
            case VOIDFORGED -> tool(alloy, 1700, 10, 4.5F, 13);
            case PRIMORDIAL -> tool(alloy, 2000, 10, 5, 18);
        };
    }

    private static Tier tool(Alloy alloy, int uses, float speed, float damage, int enchantability) {
        return new SimpleTier(alloy.strong() ? BlockTags.INCORRECT_FOR_NETHERITE_TOOL : BlockTags.INCORRECT_FOR_DIAMOND_TOOL, uses, speed, damage, enchantability, () -> Ingredient.of(ingots(alloy)));
    }

    private static int wear(Alloy alloy) {
        return switch (alloy) {
            case BLOOD_STEEL, SANGUINE_THAUMIUM -> 30;
            case AURIC_THAUMIUM -> 28;
            case VOIDFORGED -> 36;
            case PRIMORDIAL -> 40;
        };
    }

    private static ArmorMaterial armor(Alloy alloy) {
        return new ArmorMaterial(DEFENSE, material(alloy).getEnchantmentValue(), alloy.strong() ? SoundEvents.ARMOR_EQUIP_NETHERITE : SoundEvents.ARMOR_EQUIP_IRON,
                () -> Ingredient.of(ingots(alloy)), List.of(new ArmorMaterial.Layer(Bloodforge.id(alloy.id()))), alloy.strong() ? 3 : 2, alloy.strong() ? 0.1F : 0);
    }

    public static void register(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        DeferredRegister<ArmorMaterial> materials = DeferredRegister.create(Registries.ARMOR_MATERIAL, Bloodforge.MOD_ID);
        boolean spears = ModList.get().isLoaded("vanillabackport");
        List<DeferredItem<? extends Item>> all = new ArrayList<>();
        for (Alloy alloy : Alloy.values()) {
            if (!alloy.available()) continue;
            String name = alloy.id() + "_";
            Tier material = material(alloy);
            all.add(items.registerItem(name + "sword", props -> new SwordItem(material, Lance.props(alloy, props).attributes(SwordItem.createAttributes(material, 3, -2.4F)))));
            all.add(items.registerItem(name + "pickaxe", props -> new PickaxeItem(material, Lance.props(alloy, props).attributes(PickaxeItem.createAttributes(material, 1, -2.8F)))));
            all.add(items.registerItem(name + "axe", props -> new AxeItem(material, Lance.props(alloy, props).attributes(AxeItem.createAttributes(material, 5, -3)))));
            all.add(items.registerItem(name + "shovel", props -> new ShovelItem(material, Lance.props(alloy, props).attributes(ShovelItem.createAttributes(material, 1.5F, -3)))));
            if (spears) all.add(items.registerItem(name + "spear", props -> WithBackport.spear(Lance.of(alloy), Lance.props(alloy, props))));
            List<DeferredItem<? extends Item>> worn = new ArrayList<>();
            DeferredHolder<ArmorMaterial, ArmorMaterial> armor = materials.register(alloy.id(), () -> armor(alloy));
            for (ArmorItem.Type type : ARMOR) worn.add(items.registerItem(name + type.getName(), props -> new ArmorItem(armor, type, Lance.props(alloy, props).durability(type.getDurability(wear(alloy))))));
            WORN.put(alloy, worn);
            all.addAll(worn);
        }
        materials.register(modBus);
        items.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().location().equals(Bloodforge.id("bloodforge")) && Feature.ALLOY_GEAR.on() && Feature.ALLOYS.on()) all.forEach(event::accept);
        });
        AlloyStrikes.register();
        NeoForge.EVENT_BUS.addListener(AlloyGear::strengthen);
        NeoForge.EVENT_BUS.addListener(AlloyGear::describe);
    }

    // Vanilla Backport brings spears, and Java looks a returned class up as soon as it loads the class around it
    private static final class WithBackport {
        static Item spear(Lance lance, Item.Properties props) {
            return new SpearItem(lance.tier(), lance.swing(), lance.multiplier(), lance.delay(), lance.dismountTime(), lance.dismountSpeed(),
                    lance.knockbackTime(), lance.knockbackSpeed(), lance.damageTime(), lance.damageSpeed(), props);
        }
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
                new AttributeModifier(Bloodforge.id(id + slot.getName()), amount, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.bySlot(slot)));
    }
}
