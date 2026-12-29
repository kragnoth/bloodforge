package com.kragnoth.bloodforge.metal;

import com.leclowndu93150.thaumaturge.content.equipment.GearWarp;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ToolMaterial;
import org.jspecify.annotations.Nullable;
import pro.mikey.justhammers.HammerItem;

/** Mends itself by a point a second and warps its holder, like Thaumaturge's other void tools. */
final class VoidHammer extends HammerItem {
    VoidHammer(Properties props, ToolMaterial material, int width, int depth, int level) {
        super(GearWarp.with(props, 1), material, width, depth, level);
    }

    @Override
    public void inventoryTick(ItemStack stack, ServerLevel level, Entity entity, @Nullable EquipmentSlot slot) {
        super.inventoryTick(stack, level, entity, slot);
        if (entity instanceof LivingEntity && stack.isDamaged() && entity.tickCount % 20 == 0) stack.setDamageValue(stack.getDamageValue() - 1);
    }
}
