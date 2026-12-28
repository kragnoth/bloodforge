package com.kragnoth.bloodforge.mixin.neovitae;

import com.kragnoth.bloodforge.Deeds;
import com.kragnoth.bloodforge.links.RitualGears;
import com.breakinblocks.neovitae.common.blockentity.MasterRitualStoneBlockEntity;
import com.breakinblocks.neovitae.ritual.IMasterRitualStone;
import com.breakinblocks.neovitae.ritual.Ritual;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.kragnoth.bloodforge.rite.Tolling;
import com.llamalad7.mixinextras.injector.wrapoperation.Operation;
import com.llamalad7.mixinextras.injector.wrapoperation.WrapOperation;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(MasterRitualStoneBlockEntity.class)
abstract class MasterRitualStoneMixin implements Tolling.Stone {
    @Shadow
    private Ritual currentRitual;
    @Shadow
    private long runningTime;
    @Unique
    private boolean bloodforge$onBeat;
    @Unique
    private long bloodforge$until;

    @Override
    public long bloodforge$sinceBeat() {
        return currentRitual == null ? -1 : runningTime % bloodforge$beat();
    }

    @Override
    public long bloodforge$beat() {
        return Tolling.beat(currentRitual == null ? 0 : currentRitual.getRefreshTime());
    }

    @Override
    public void bloodforge$toll(boolean onBeat, long until) {
        bloodforge$onBeat = onBeat;
        bloodforge$until = until;
    }

    @WrapOperation(method = "performRitual", at = @At(value = "INVOKE", target = "Lcom/breakinblocks/neovitae/ritual/Ritual;performRitual(Lcom/breakinblocks/neovitae/ritual/IMasterRitualStone;)V"))
    private void bloodforge$toll(Ritual ritual, IMasterRitualStone stone, Operation<Void> perform) {
        MasterRitualStoneBlockEntity self = (MasterRitualStoneBlockEntity) (Object) this;
        if (!ModList.get().isLoaded("create") || !(self.getLevel() instanceof ServerLevel level)) {
            perform.call(ritual, stone);
            return;
        }
        if (bloodforge$sinceBeat() == 0) Tolling.tick(level, self.getBlockPos());
        boolean tolled = level.getGameTime() < bloodforge$until;
        boolean geared = ModList.get().isLoaded("lineshaft") && RitualGears.aligned(level, self.getBlockPos());
        if (geared) Deeds.near(level, self.getBlockPos(), "geared_ritual");
        int before = tolled || geared ? AnimaHelper.getAnima(self.getOwner()).getCurrentEV() : 0;
        perform.call(ritual, stone);
        if (tolled || geared) Tolling.settle(self, before, tolled, bloodforge$onBeat, geared);
    }
}
