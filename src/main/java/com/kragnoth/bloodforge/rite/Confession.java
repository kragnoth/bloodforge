package com.kragnoth.bloodforge.rite;

import com.kragnoth.bloodforge.Deeds;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;

/** Fight your own shadow once for each stage of warp you want to be rid of. */
public final class Confession extends Duel {
    /** Where Thaumaturge's warp gets worse. Each fight brings it down to the next mark. */
    private static final int[] MARKS = {50, 25, 10, 0};
    private static final int SPIRITUS = 10;
    private static final Item[] RAGS = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

    private int fights;

    private Confession(ServerLevel level, BlockPos circle) {
        super(level, circle);
    }

    public static void register() {
        Duel.register();
        NeoForge.EVENT_BUS.addListener(Confession::begin);
    }

    private static int removable(ServerPlayer player) {
        var warp = WarpHelper.getWarp(player);
        return warp.get(WarpType.NORMAL) + warp.get(WarpType.TEMPORARY);
    }

    private static int target(int warp) {
        for (int mark : MARKS) {
            if (mark < warp) return mark;
        }
        return 0;
    }

    private static void begin(PlayerInteractEvent.RightClickBlock event) {
        Player who = event.getEntity();
        if (!who.isSecondaryUseActive() || !Feature.CONFESSION_CIRCLE.on() || !SpiritusHelper.hasSpiritus(event.getItemStack())
                || !freeCircle(event.getLevel(), event.getPos())) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(who instanceof ServerPlayer player) || busy(player, event.getPos())) return;
        Confession rite = new Confession(player.serverLevel(), event.getPos());
        if (peaceful(player.level())) rite.say(player, "peaceful");
        else if (removable(player) == 0) rite.say(player, "nothing");
        else if (SpiritusHelper.getSpiritus(event.getItemStack(), SpiritusType.RAW) < SPIRITUS) rite.say(player, "spiritus");
        else rite.open(player);
    }

    @Override
    protected void say(ServerPlayer player, String key) {
        player.displayClientMessage(Component.translatable("message.bloodforge.confession." + key), true);
    }

    @Override
    protected boolean stillOn() {
        return Feature.CONFESSION_CIRCLE.on();
    }

    private static boolean pay(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack gem = player.getInventory().getItem(slot);
            if (SpiritusHelper.getSpiritus(gem, SpiritusType.RAW) < SPIRITUS) continue;
            SpiritusHelper.drainSpiritus(gem, SpiritusType.RAW, SPIRITUS, true);
            return true;
        }
        return false;
    }

    @Override
    protected Mob raise(ServerPlayer player) {
        if (!pay(player)) {
            say(player, "spiritus");
            return null;
        }
        ItemStack[] armour = new ItemStack[WORN.length];
        for (int i = 0; i < WORN.length; i++) {
            armour[i] = player.getItemBySlot(WORN[i]);
            if (armour[i].isEmpty()) {
                armour[i] = new ItemStack(RAGS[i]);
                armour[i].set(DataComponents.DYED_COLOR, new DyedItemColor(0x120C18, true));
            }
        }
        Mob shadow = empty(player, Component.translatable("entity.bloodforge.shadow", player.getDisplayName()), armour, player.getMainHandItem(), 30 + 10 * fights, 4 + fights);
        fights++;
        return shadow;
    }

    @Override
    protected boolean won(ServerPlayer player) {
        var warp = WarpHelper.getWarp(player);
        int total = warp.get(WarpType.NORMAL) + warp.get(WarpType.TEMPORARY) + warp.get(WarpType.PERMANENT);
        int remove = Math.min(total - target(total), removable(player));
        int temporary = Math.min(remove, warp.get(WarpType.TEMPORARY));
        WarpHelper.addWarp(player, -temporary, WarpType.TEMPORARY);
        WarpHelper.addWarp(player, temporary - remove, WarpType.NORMAL);
        boolean more = removable(player) > 0;
        Deeds.done(player, "beat_shadow");
        say(player, more ? "stage" : "done");
        return more;
    }
}
