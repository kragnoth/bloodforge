package com.kragnoth.bloodforge.wing;

import com.breakinblocks.neovitae.common.item.dungeon.ItemDungeonKey;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;

import java.util.List;
import java.util.function.Consumer;

/** Opens any door a standard key would, onto a room that wasn't there before. */
public final class EldritchKey extends ItemDungeonKey {
    public EldritchKey(Properties props) {
        super(props, "Eldritch", "standard_rooms", "connective_corridors");
    }

    @Override
    public List<Identifier> getValidResourceLocations(List<Identifier> pools) {
        return canOpenDoor(pools) ? List.of(EldritchWing.POOL) : List.of();
    }

    @Override
    @SuppressWarnings("deprecation")
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        tooltip.accept(Component.translatable("item.bloodforge.eldritch_key.desc").withStyle(ChatFormatting.GRAY));
    }
}
