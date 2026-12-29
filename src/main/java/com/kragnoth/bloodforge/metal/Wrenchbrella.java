package com.kragnoth.bloodforge.metal;

import com.simibubi.create.content.equipment.wrench.WrenchItem;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/**
 * An iron umbrella that is also Create's wrench. Sneaking and using it in the air turns it around: point out to fight,
 * hook out to wrench. Two items, so that only the hook is a wrench; enchantments, wear and names move along.
 */
public final class Wrenchbrella {
    private static final int TURNING = 10;
    private static DeferredItem<Point> point;
    private static DeferredItem<Hook> hook;

    private Wrenchbrella() {}

    static DeferredItem<Point> register(DeferredRegister.Items items) {
        point = items.registerItem("wrenchbrella", props -> new Point(Umbrellas.Tier.IRON.spear.apply(props)));
        hook = items.registerItem("wrenchbrella_hook", props -> new Hook(props.durability(ToolMaterial.IRON.durability())
                .repairable(ToolMaterial.IRON.repairItems()).enchantable(ToolMaterial.IRON.enchantmentValue())
                .attributes(ItemAttributeModifiers.builder()
                        .add(Attributes.ATTACK_DAMAGE, new AttributeModifier(Item.BASE_ATTACK_DAMAGE_ID, 4, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .add(Attributes.ATTACK_SPEED, new AttributeModifier(Item.BASE_ATTACK_SPEED_ID, -2.9, AttributeModifier.Operation.ADD_VALUE), EquipmentSlotGroup.MAINHAND)
                        .build())));
        return point;
    }

    /** Whether Create should take this for its wrench. */
    public static boolean wrenches(ItemStack stack) {
        return stack.getItem() instanceof Hook;
    }

    /** Null if it isn't being turned around. */
    private static InteractionResult turn(Level level, Player player, InteractionHand hand, Item other) {
        if (!player.isSecondaryUseActive()) return null;
        // at a block, sneaking belongs to the wrench
        if (Item.getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE).getType() == HitResult.Type.BLOCK) return InteractionResult.PASS;
        ItemStack turned = player.getItemInHand(hand).transmuteCopy(other);
        player.getCooldowns().addCooldown(turned, TURNING);  // or a held button would spin it
        level.playSound(player, player.blockPosition(), SoundEvents.SPEAR_USE.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
        return InteractionResult.SUCCESS.heldItemTransformedTo(turned);
    }

    static final class Point extends Umbrella {
        Point(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            InteractionResult turned = turn(level, player, hand, hook.get());
            return turned != null ? turned : super.use(level, player, hand);
        }
    }

    static final class Hook extends WrenchItem {
        Hook(Properties props) {
            super(props);
        }

        @Override
        public InteractionResult use(Level level, Player player, InteractionHand hand) {
            InteractionResult turned = turn(level, player, hand, point.get());
            return turned != null ? turned : super.use(level, player, hand);
        }

        @Override
        public void hurtEnemy(ItemStack stack, net.minecraft.world.entity.LivingEntity target, net.minecraft.world.entity.LivingEntity attacker) {
            stack.hurtAndBreak(1, attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        }
    }
}
