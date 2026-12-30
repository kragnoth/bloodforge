package com.kragnoth.bloodforge.metal;

import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.common.item.soul.ISentientTool;
import com.breakinblocks.neovitae.common.item.soul.SentientPickaxeItem;
import com.breakinblocks.neovitae.common.item.soul.SentientToolHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import pro.mikey.justhammers.HammerItem;

import java.util.List;

/** A hammer that Spiritus strengthens exactly as it does NeoVitae's sentient pickaxe, which does all the sums. */
final class SentientHammer extends HammerItem implements ISentientTool {
    SentientHammer(Tier material, int width, int depth, int level) {
        super(material, width, depth, level);
    }

    private static SentientPickaxeItem pickaxe() {
        return (SentientPickaxeItem) NVItems.SENTIENT_PICKAXE.get();
    }

    @Override
    public double[] getDamageForSpiritusType(SpiritusType type) {
        return pickaxe().getDamageForSpiritusType(type);
    }

    @Override
    public void recalculatePowers(ItemStack stack, Level level, Player player) {
        pickaxe().recalculatePowers(stack, level, player);
    }

    @Override
    public String getTooltipKey() {
        return pickaxe().getTooltipKey();
    }

    @Override
    public float getDestroySpeed(ItemStack stack, BlockState state) {
        float speed = super.getDestroySpeed(stack, state);
        return speed > 1 ? (float) (speed + SentientToolHelper.getDigSpeedBonus(stack)) : speed;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        return pickaxe().use(level, player, hand);
    }

    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        return pickaxe().hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return pickaxe().onLeftClickEntity(stack, player, entity);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean held) {
        pickaxe().inventoryTick(stack, level, entity, slot, held);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, tooltip, flag);
        pickaxe().appendHoverText(stack, context, tooltip, flag);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean moved) {
        return before.getItem() != after.getItem();
    }
}
