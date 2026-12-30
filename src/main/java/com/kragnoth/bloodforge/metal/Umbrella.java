package com.kragnoth.bloodforge.metal;

import com.blackgear.vanillabackport.common.level.items.spear.SpearItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.ItemAbility;

/** A spear that opens and blocks like a shield where other spears charge. */
public class Umbrella extends SpearItem {
    Umbrella(Lance lance, Properties props) {
        super(lance.tier(), lance.swing(), lance.multiplier(), lance.delay(), lance.dismountTime(), lance.dismountSpeed(), lance.knockbackTime(),
                lance.knockbackSpeed(), lance.damageTime(), lance.damageSpeed(), props);
    }

    /** Held open. */
    public static boolean raised(LivingEntity holder) {
        return holder.isUsingItem() && holder.getUseItem().getItem() instanceof Umbrella;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        player.startUsingItem(hand);
        level.playSound(player, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), SoundSource.PLAYERS, 0.8F, 1.3F);
        return InteractionResultHolder.consume(player.getItemInHand(hand));
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.BLOCK;
    }

    @Override
    public boolean canPerformAction(ItemStack stack, ItemAbility ability) {
        return ability == ItemAbilities.SHIELD_BLOCK || super.canPerformAction(stack, ability);
    }
}
