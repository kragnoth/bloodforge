package com.kragnoth.bloodforge.casting;

import com.kragnoth.bloodforge.Bloodforge;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyItem;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Items of the slate line; the line itself is recipes. */
public final class Slates {
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bloodforge.MOD_ID);

    public static final DeferredItem<Item> SEARED = ITEMS.registerSimpleItem("seared_tabula");
    public static final DeferredItem<SequencedAssemblyItem> UNFINISHED = ITEMS.registerItem("unfinished_tabula", SequencedAssemblyItem::new);

    private Slates() {}

    public static void register(IEventBus modBus) {
        ITEMS.register(modBus);
    }
}
