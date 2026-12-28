package com.kragnoth.bloodforge.mixin.blightworks;

import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.links.BloodArbor;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(GrinderHeadBlockEntity.class)
abstract class GrinderHeadBlockEntityMixin implements BloodArbor.Head {
    @Unique
    private boolean bloodforge$arbor;

    @Override
    public boolean bloodforge$arbor() {
        return bloodforge$arbor;
    }

    @Override
    public void bloodforge$arbor(boolean fitted) {
        bloodforge$arbor = fitted;
    }

    @Inject(method = "write", at = @At("TAIL"))
    private void bloodforge$write(ValueOutput tag, boolean clientPacket, CallbackInfo info) {
        if (bloodforge$arbor) tag.putBoolean("BloodforgeArbor", true);
    }

    @Inject(method = "read", at = @At("TAIL"))
    private void bloodforge$read(ValueInput tag, boolean clientPacket, CallbackInfo info) {
        bloodforge$arbor = tag.getBooleanOr("BloodforgeArbor", false);
    }

    @Inject(method = "destroy", at = @At("HEAD"))
    private void bloodforge$spill(CallbackInfo info) {
        if (Feature.BLOOD_ARBOR.available()) BloodArbor.spill((GrinderHeadBlockEntity) (Object) this);
    }
}
