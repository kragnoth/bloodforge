package com.kragnoth.bloodforge.metal;

import net.minecraft.core.component.DataComponents;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.DamageTypeTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ItemUseAnimation;
import net.minecraft.world.item.component.BlocksAttacks;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** A spear that opens and blocks like a shield where other spears charge. */
public class Umbrella extends Item {
    public Umbrella(Properties spear) {
        super(spear.delayedComponent(DataComponents.BLOCKS_ATTACKS, context -> new BlocksAttacks(0.25F, 1,
                List.of(new BlocksAttacks.DamageReduction(90, Optional.empty(), 0, 1)), new BlocksAttacks.ItemDamageFunction(3, 1, 1),
                Optional.of(context.getOrThrow(DamageTypeTags.BYPASSES_SHIELD)), Optional.of(SoundEvents.SHIELD_BLOCK), Optional.of(SoundEvents.SHIELD_BREAK))));
    }

    /** Held open. One raised to be thrown is also in use, but rolled up. */
    public static boolean raised(LivingEntity holder) {
        ItemStack stack = holder.getUseItem();
        return stack.getItem() instanceof Umbrella && stack.getUseAnimation() == ItemUseAnimation.BLOCK;
    }

    @Override
    public InteractionResult use(Level level, Player player, InteractionHand hand) {
        InteractionResult result = super.use(level, player, hand);
        if (raised(player)) level.playSound(player, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), SoundSource.PLAYERS, 0.8F, 1.3F);
        return result;
    }
}
