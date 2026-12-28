package com.kragnoth.bloodforge.gauge;

import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.world.item.ItemStack;

import java.util.List;

public final class AltarGauge {
    private AltarGauge() {}

    public static void tooltip(AraVitaeTile altar, AltarWork work, List<Component> tooltip) {
        tooltip.add(Component.literal("    ").append(altar.getBlockState().getBlock().getName()));
        line(tooltip, ChatFormatting.GRAY, "tier", Component.literal(String.valueOf(altar.getTier())).withStyle(ChatFormatting.GOLD));
        line(tooltip, ChatFormatting.GRAY, "blood", number(altar.getMainTank()).withStyle(ChatFormatting.GOLD),
                number(altar.getMainCapacity()).withStyle(ChatFormatting.DARK_GRAY));
        ItemStack stack = altar.inv.getStackInSlot(0);
        switch (work.kind()) {
            case RECIPE -> {
                line(tooltip, ChatFormatting.GRAY, "crafting", Component.literal((int) (work.progress(altar) * 100) + "%").withStyle(ChatFormatting.GOLD));
                int missing = work.missing(altar);
                if (missing > 0) line(tooltip, ChatFormatting.RED, "missing_blood", number(missing));
            }
            case LOW_TIER -> line(tooltip, ChatFormatting.RED, "missing_tier", work.tier());
            case NO_RECIPE -> line(tooltip, ChatFormatting.DARK_GRAY, "no_recipe", stack.getHoverName());
            case IDLE -> {}
        }
    }

    private static MutableComponent number(int amount) {
        return CreateLang.number(amount).component();
    }

    private static void line(List<Component> tooltip, ChatFormatting style, String key, Object... args) {
        tooltip.add(Component.literal("     ").append(Component.translatable("bloodforge.altar_gauge." + key, args).withStyle(style)));
    }
}
