package com.kragnoth.bloodforge.mixin.justhammers;

import com.kragnoth.bloodforge.metal.HammerDig;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.phys.BlockHitResult;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import pro.mikey.justhammers.HammerItem;
import pro.mikey.justhammers.client.SelectionOutlineRender;

import java.util.stream.Stream;

@Mixin(value = SelectionOutlineRender.class, remap = false)
abstract class SelectionOutlineRenderMixin {
    /** Outlines what the hammer will take, not its whole box. */
    @WrapOperation(method = "render", at = @At(value = "INVOKE", target = "Lnet/minecraft/core/BlockPos;betweenClosedStream(Lnet/minecraft/world/level/levelgen/structure/BoundingBox;)Ljava/util/stream/Stream;"))
    private static Stream<BlockPos> bloodforge$outline(BoundingBox box, Operation<Stream<BlockPos>> whole) {
        Minecraft mc = Minecraft.getInstance();
        if (!HammerDig.on() || mc.player == null || !(mc.hitResult instanceof BlockHitResult hit)) return whole.call(box);
        ItemStack held = mc.player.getMainHandItem();
        // the box is only dug from the main hand
        if (!(held.getItem() instanceof HammerItem hammer)) return Stream.empty();
        return HammerDig.area(mc.player.level(), mc.player, held, hammer, hit.getBlockPos(), hit.getDirection()).stream();
    }
}
