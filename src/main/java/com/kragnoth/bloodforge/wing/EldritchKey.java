package com.kragnoth.bloodforge.wing;

import com.breakinblocks.neovitae.common.item.dungeon.ItemDungeonKey;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

import java.util.List;

/** Opens any door a standard key would, onto a room that wasn't there before. */
public final class EldritchKey extends ItemDungeonKey {
    public EldritchKey() {
        super("Eldritch", "standard_rooms", "connective_corridors");
    }

    @Override
    public List<ResourceLocation> getValidResourceLocations(List<ResourceLocation> pools) {
        return canOpenDoor(pools) ? List.of(EldritchWing.POOL) : List.of();
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(Component.translatable("item.bloodforge.eldritch_key.desc").withStyle(ChatFormatting.GRAY));
    }
}
