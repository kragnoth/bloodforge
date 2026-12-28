package com.kragnoth.bloodforge.lantern;

import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.fluids.SimpleFluidContent;

public class LanternItem extends Item {
    public static final int FLUID_CAPACITY = 2000;
    public static final int VIS_CAPACITY = 100;
    private static final int VIS_PER_USE = 10;

    public LanternItem(Properties properties) {
        super(properties.stacksTo(1).fireResistant());
    }

    public static Flame flame(ItemStack stack) {
        if (stack.has(LastLantern.BURNT_OUT)) return Flame.OUT;
        if (stack.getOrDefault(LastLantern.VIS, 0) > 0) return Flame.VIS;
        var fluid = stack.getOrDefault(LastLantern.FLUID, SimpleFluidContent.EMPTY);
        return fluid.isEmpty() ? Flame.NONE : fluid.is(LastLantern.BLOOD) ? Flame.BLOOD : Flame.FUEL;
    }

    static int amount(ItemStack stack) {
        int vis = stack.getOrDefault(LastLantern.VIS, 0);
        return vis > 0 ? vis : stack.getOrDefault(LastLantern.FLUID, SimpleFluidContent.EMPTY).getAmount();
    }

    static void burn(ItemStack stack, int units) {
        int vis = stack.getOrDefault(LastLantern.VIS, 0);
        if (vis > 0) {
            if (vis > units) stack.set(LastLantern.VIS, vis - units);
            else stack.remove(LastLantern.VIS);
        } else {
            var fluid = stack.getOrDefault(LastLantern.FLUID, SimpleFluidContent.EMPTY).copy();
            fluid.shrink(units);
            if (fluid.isEmpty()) stack.remove(LastLantern.FLUID);
            else stack.set(LastLantern.FLUID, SimpleFluidContent.copyOf(fluid));
        }
        show(stack);
    }

    /** Keeps the picture in step with what's inside. */
    static void show(ItemStack stack) {
        Flame flame = flame(stack);
        if (stack.get(LastLantern.FLAME) != flame) stack.set(LastLantern.FLAME, flame);
    }

    /** Draws vis from the aura; sneaking pours out what's inside. */
    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        Flame flame = flame(stack);
        if (flame == Flame.OUT) return InteractionResultHolder.pass(stack);
        if (level.isClientSide()) return InteractionResultHolder.success(stack);
        if (player.isSecondaryUseActive()) {
            if (flame == Flame.NONE) return InteractionResultHolder.pass(stack);
            stack.remove(LastLantern.VIS);
            stack.remove(LastLantern.FLUID);
            show(stack);
            level.playSound(null, player.blockPosition(), SoundEvents.CANDLE_EXTINGUISH, SoundSource.PLAYERS, 1, 1);
            return InteractionResultHolder.success(stack);
        }
        if (flame != Flame.NONE && flame != Flame.VIS) return InteractionResultHolder.pass(stack);
        int had = stack.getOrDefault(LastLantern.VIS, 0);
        int drawn = (int) AuraHelper.drainVis(level, player.blockPosition(), Math.min(VIS_PER_USE, VIS_CAPACITY - had), true);
        if (drawn <= 0) return InteractionResultHolder.pass(stack);
        AuraHelper.drainVis(level, player.blockPosition(), drawn, false);
        stack.set(LastLantern.VIS, had + drawn);
        show(stack);
        level.playSound(null, player.blockPosition(), SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 0.8f, 1.2f);
        player.getCooldowns().addCooldown(this, 10);
        return InteractionResultHolder.success(stack);
    }

    /** Burning down shouldn't make the hand bob. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack old, ItemStack now, boolean slotChanged) {
        return slotChanged || !old.is(now.getItem());
    }

    @Override
    public boolean isBarVisible(ItemStack stack) {
        return amount(stack) > 0;
    }

    @Override
    public int getBarWidth(ItemStack stack) {
        return Math.max(1, 13 * amount(stack) / (flame(stack) == Flame.VIS ? VIS_CAPACITY : FLUID_CAPACITY));
    }

    @Override
    public int getBarColor(ItemStack stack) {
        return flame(stack).color;
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> lines, TooltipFlag flag) {
        Flame flame = flame(stack);
        if (flame == Flame.OUT) {
            lines.add(Component.translatable("tooltip.bloodforge.lantern.out." + stack.get(LastLantern.BURNT_OUT).getSerializedName()).withStyle(ChatFormatting.GRAY));
            return;
        }
        if (flame.isLit()) {
            long minutes = Math.max(1, (long) amount(stack) * flame.ticksPerUnit / 1200);
            lines.add(Component.translatable("tooltip.bloodforge.lantern." + flame.getSerializedName(), minutes).withColor(flame.color));
            lines.add(Component.translatable("tooltip.bloodforge.lantern." + flame.getSerializedName() + ".does").withStyle(ChatFormatting.GRAY));
            lines.add(Component.translatable("tooltip.bloodforge.lantern.saves").withStyle(ChatFormatting.GRAY));
        } else {
            lines.add(Component.translatable("tooltip.bloodforge.lantern.empty").withStyle(ChatFormatting.GRAY));
        }
    }
}
