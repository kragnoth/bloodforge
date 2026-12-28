package com.kragnoth.bloodforge.mixin.neovitae;

import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.blockentity.BaseBlockEntity;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.gauge.AltarGauge;
import com.kragnoth.bloodforge.gauge.AltarWork;
import com.simibubi.create.api.equipment.goggles.IHaveGoggleInformation;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

import java.util.List;

@Mixin(AraVitaeTile.class)
abstract class AraVitaeTileMixin extends BaseBlockEntity implements IHaveGoggleInformation {
    @Unique
    private @Nullable AltarWork bloodforge$work;

    AraVitaeTileMixin(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        CompoundTag tag = super.getUpdateTag(registries);
        if (Feature.ALTAR_GAUGE.on() && level instanceof ServerLevel server) {
            AltarWork.CODEC.encodeStart(NbtOps.INSTANCE, AltarWork.of(server, (AraVitaeTile) (Object) this)).ifSuccess(work -> tag.put("bloodforge_gauge", work));
        }
        return tag;
    }

    @Inject(method = "loadAdditional", at = @At("TAIL"))
    private void bloodforge$loadWork(CompoundTag tag, HolderLookup.Provider registries, CallbackInfo ci) {
        bloodforge$work = AltarWork.CODEC.parse(NbtOps.INSTANCE, tag.get("bloodforge_gauge")).result().orElse(null);
    }

    @Override
    public boolean addToGoggleTooltip(List<Component> tooltip, boolean isPlayerSneaking) {
        if (bloodforge$work == null || !Feature.ALTAR_GAUGE.on()) return false;
        AltarGauge.tooltip((AraVitaeTile) (Object) this, bloodforge$work, tooltip);
        return true;
    }
}
