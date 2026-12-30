package com.kragnoth.bloodforge.metal;

import com.blackgear.vanillabackport.client.registries.ModSoundEvents;
import com.simibubi.create.content.equipment.wrench.WrenchItem;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tiers;
import net.minecraft.world.item.component.ItemAttributeModifiers;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.HitResult;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.function.Consumer;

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
        point = items.registerItem("wrenchbrella", props -> new Point(Lance.IRON, props));
        hook = items.registerItem("wrenchbrella_hook", props -> new Hook(props.durability(Tiers.IRON.getUses())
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
    private static InteractionResultHolder<ItemStack> turn(Level level, Player player, InteractionHand hand, Item other) {
        if (!player.isSecondaryUseActive()) return null;
        // at a block, sneaking belongs to the wrench
        if (Item.getPlayerPOVHitResult(level, player, ClipContext.Fluid.NONE).getType() == HitResult.Type.BLOCK) return InteractionResultHolder.pass(player.getItemInHand(hand));
        ItemStack turned = player.getItemInHand(hand).transmuteCopy(other);
        player.getCooldowns().addCooldown(other, TURNING);  // or a held button would spin it
        level.playSound(player, player.blockPosition(), ModSoundEvents.SPEAR_USE.value(), SoundSource.PLAYERS, 0.6F, 1.4F);
        return InteractionResultHolder.success(turned);
    }

    static final class Point extends Umbrella {
        Point(Lance lance, Properties props) {
            super(lance, props);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            InteractionResultHolder<ItemStack> turned = turn(level, player, hand, hook.get());
            return turned != null ? turned : super.use(level, player, hand);
        }
    }

    static final class Hook extends WrenchItem {
        Hook(Properties props) {
            super(props);
        }

        @Override
        public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
            InteractionResultHolder<ItemStack> turned = turn(level, player, hand, point.get());
            return turned != null ? turned : super.use(level, player, hand);
        }

        /** Create draws its own wrench in the place of whatever is one. */
        @Override
        public void initializeClient(Consumer<IClientItemExtensions> extensions) {}

        @Override
        public int getEnchantmentValue() {
            return Tiers.IRON.getEnchantmentValue();
        }

        @Override
        public boolean isValidRepairItem(ItemStack stack, ItemStack material) {
            return Tiers.IRON.getRepairIngredient().test(material);
        }

        @Override
        public boolean hurtEnemy(ItemStack stack, net.minecraft.world.entity.LivingEntity target, net.minecraft.world.entity.LivingEntity attacker) {
            return true;
        }

        @Override
        public void postHurtEnemy(ItemStack stack, net.minecraft.world.entity.LivingEntity target, net.minecraft.world.entity.LivingEntity attacker) {
            stack.hurtAndBreak(1, attacker, net.minecraft.world.entity.EquipmentSlot.MAINHAND);
        }
    }
}
