package com.kragnoth.bloodforge;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.tree.Saw;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.tags.TagLoader;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.RegisterEvent;

import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * Plain stand-ins for the blocks and items whose mods are missing, so worlds keep them until the mods come back.
 * They are in no creative tab, tag or recipe: nobody meets one who didn't have it before.
 */
public final class Resting {
    private static final Set<String> BLOCKS = new LinkedHashSet<>(List.of("tainted_loam", "demon_loam"));
    private static final Set<String> ITEMS = new LinkedHashSet<>(List.of("ichor_bucket", "seared_tabula", "unfinished_tabula", "eldritch_key", "blood_arbor", "blood_meal", "aura_petal",
            "lantern_frame", "last_lantern", "unfinished_last_lantern", "seal_gardener", "seal_breeder", "seal_acolyte", "wrenchbrella", "wrenchbrella_hook"));
    private static final Set<Identifier> ABSENT = new HashSet<>();

    static {
        List<String> alloys = List.of("blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged", "primordial");
        for (String alloy : alloys) {
            BLOCKS.add(alloy + "_block");
            ITEMS.add("molten_" + alloy + "_bucket");
            for (String form : List.of("ingot", "nugget", "plate", "sword", "pickaxe", "axe", "shovel", "spear", "helmet", "chestplate", "leggings", "boots", "umbrella")) ITEMS.add(alloy + "_" + form);
            if (!alloy.equals("primordial")) for (String round : List.of("pistol", "magnum", "rifle", "heavy")) ITEMS.add(alloy + "_" + round + "_round");
            hammers(alloy);
        }
        List.of("copper", "blister_steel", "thaumium", "void", "sentient").forEach(Resting::hammers);
        ITEMS.addAll(BLOCKS);
    }

    private Resting() {}

    private static void hammers(String metal) {
        for (String size : List.of("", "impact_", "reinforced_", "reinforced_impact_", "destructor_")) ITEMS.add(metal + "_" + size + "hammer");
    }

    static void register(IEventBus modBus) {
        // last, when everything that has its mods is in
        modBus.addListener(EventPriority.LOWEST, (RegisterEvent event) -> {
            event.register(Registries.BLOCK, blocks -> {
                for (String name : BLOCKS) {
                    Identifier id = Bloodforge.id(name);
                    if (!event.getRegistry().containsKey(id)) blocks.register(id, new Block(BlockBehaviour.Properties.of().strength(1).setId(ResourceKey.create(Registries.BLOCK, id))));
                }
            });
            event.register(Registries.ITEM, items -> {
                for (String name : ITEMS) {
                    Identifier id = Bloodforge.id(name);
                    if (event.getRegistry().containsKey(id)) continue;
                    Item.Properties props = new Item.Properties().setId(ResourceKey.create(Registries.ITEM, id));
                    items.register(id, BLOCKS.contains(name) ? new BlockItem(BuiltInRegistries.BLOCK.getValue(id), props.useBlockDescriptionPrefix()) : new Item(props));
                    ABSENT.add(id);
                }
            });
        });
    }

    /** Recipes show whatever a tag holds, so the tags leave the stand-ins out. Loot takes its enchantments from a tag too. */
    public static void leaveOut(Collection<List<TagLoader.EntryWithSource>> tags) {
        boolean sawing = Feature.SAW_ENCHANTMENT.on();
        if (sawing && ABSENT.isEmpty()) return;
        tags.forEach(entries -> entries.removeIf(entry -> !entry.entry().isTag() && (ABSENT.contains(entry.entry().getId()) || !sawing && entry.entry().getId().equals(Saw.ID))));
    }
}
