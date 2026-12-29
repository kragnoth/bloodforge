package com.kragnoth.bloodforge.metal;

import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.common.item.soul.ISentientTool;
import com.breakinblocks.neovitae.common.item.soul.SentientPickaxeItem;
import com.breakinblocks.neovitae.common.item.soul.SentientToolHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import pro.mikey.justhammers.HammerItem;

import java.util.function.Consumer;

/** A hammer that Spiritus strengthens exactly as it does NeoVitae's sentient pickaxe, which does all the sums. */
final class SentientHammer extends HammerItem implements ISentientTool {
    SentientHammer(Properties props, ToolMaterial material, int width, int depth, int level) {
        super(props.component(NVDataComponents.SPIRITUS_TYPE, SpiritusType.RAW).component(NVDataComponents.SIGIL_ACTIVATED, false), material, width, depth, level);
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
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        return pickaxe().use(level, player, hand);
    }

    @Override
    public void hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        pickaxe().hurtEnemy(stack, target, attacker);
    }

    @Override
    public boolean onLeftClickEntity(ItemStack stack, Player player, Entity entity) {
        return pickaxe().onLeftClickEntity(stack, player, entity);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        pickaxe().inventoryTick(stack, level, entity, slot);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
        super.appendHoverText(stack, context, display, tooltip, flag);
        pickaxe().appendHoverText(stack, context, display, tooltip, flag);
    }

    @Override
    public boolean shouldCauseReequipAnimation(ItemStack before, ItemStack after, boolean moved) {
        return before.getItem() != after.getItem();
    }
}
