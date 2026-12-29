package com.kragnoth.bloodforge.fix;

import com.kragnoth.bloodforge.config.Feature;
import com.stal111.forbidden_arcanus.common.event.EntityEvents;
import com.stal111.forbidden_arcanus.common.item.modifier.SoulboundInventory;
import com.stal111.forbidden_arcanus.core.init.other.ModAttachmentTypes;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;

/**
 * Forbidden & Arcanus takes soulbound items away before other mods can prevent the death, and never forgets the ones it
 * gave back. Here they are taken after the Last Lantern and charms had their say, but before Corpse looks at the
 * inventory. A death prevented later than that returns them.
 */
public final class Soulbound {
    private static final ThreadLocal<Boolean> TAKING = ThreadLocal.withInitial(() -> false);

    private Soulbound() {}

    /** After the Last Lantern: listeners of one priority run in the order they were added. */
    public static void register() {
        NeoForge.EVENT_BUS.addListener(EventPriority.LOW, Soulbound::take);
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, true, LivingDeathEvent.class, Soulbound::prevented);
    }

    /** Whether Forbidden & Arcanus has to wait. */
    public static boolean waits() {
        return Feature.SOULBOUND.on() && !TAKING.get();
    }

    private static void take(LivingDeathEvent event) {
        if (!Feature.SOULBOUND.on()) return;
        TAKING.set(true);
        try {
            EntityEvents.onLivingDeath(event);
        } finally {
            TAKING.remove();
        }
    }

    private static void prevented(LivingDeathEvent event) {
        if (event.isCanceled() && Feature.SOULBOUND.on() && event.getEntity() instanceof ServerPlayer player) giveBack(player);
    }

    /** Returns what is kept for the player, once. A slot that is in use keeps what it has. */
    public static void giveBack(ServerPlayer player) {
        SoulboundInventory kept = player.getData(ModAttachmentTypes.SOULBOUND_INVENTORY);
        player.removeData(ModAttachmentTypes.SOULBOUND_INVENTORY);
        for (SoulboundInventory.Entry entry : kept.entries()) {
            if (player.getInventory().getItem(entry.slot()).isEmpty()) player.getInventory().setItem(entry.slot(), entry.stack());
            else player.getInventory().placeItemBackInInventory(entry.stack());
        }
    }
}
