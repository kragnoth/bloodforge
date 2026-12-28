package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.fuel.BurnerBlaze;
import com.simibubi.create.content.processing.burner.BlazeBurnerBlockEntity;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(BlazeBurnerBlockEntity.class)
abstract class BlazeBurnerBlockEntityMixin implements BurnerBlaze.Burner {
    @Unique
    private BurnerBlaze.Tank bloodforge$tank;

    @Shadow
    protected abstract boolean tryUpdateFuel(ItemStack fuel, boolean forceOverflow, boolean simulate);

    @Override
    public BurnerBlaze.Tank bloodforge$tank() {
        if (bloodforge$tank == null) bloodforge$tank = new BurnerBlaze.Tank((BlockEntity) (Object) this);
        return bloodforge$tank;
    }

    @Override
    public boolean bloodforge$burn(ItemStack fuel) {
        return tryUpdateFuel(fuel, false, false);
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void bloodforge$write(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        bloodforge$tank().write(tag);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void bloodforge$read(CompoundTag tag, HolderLookup.Provider registries, boolean clientPacket, CallbackInfo ci) {
        bloodforge$tank().read(tag);
    }

    @Inject(method = "tick", at = @At("TAIL"))
    private void bloodforge$burnBlaze(CallbackInfo ci) {
        var level = ((BlockEntity) (Object) this).getLevel();
        if (level != null && !level.isClientSide() && level.getGameTime() % 20 == 0) bloodforge$tank().burn();
    }
}
