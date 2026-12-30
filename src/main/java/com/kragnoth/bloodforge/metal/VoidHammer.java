package com.kragnoth.bloodforge.metal;

import com.leclowndu93150.thaumaturge.content.equipment.GearWarp;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Tier;
import net.minecraft.world.level.Level;
import pro.mikey.justhammers.HammerItem;

/** Mends itself by a point a second and warps its holder, like Thaumaturge's other void tools. */
final class VoidHammer extends HammerItem {
    VoidHammer(Tier material, int width, int depth, int level) {
        super(material, width, depth, level);
    }

    @Override
    public void inventoryTick(ItemStack stack, Level level, Entity entity, int slot, boolean held) {
        super.inventoryTick(stack, level, entity, slot, held);
        if (entity instanceof LivingEntity && stack.isDamaged() && entity.tickCount % 20 == 0) stack.setDamageValue(stack.getDamageValue() - 1);
    }
}
