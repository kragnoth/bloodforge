package com.kragnoth.bloodforge.mixin.thaumaturge;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionStabilitySurvey;
import com.llamalad7.mixinextras.injector.ModifyReturnValue;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;

@Mixin(InfusionStabilitySurvey.class)
abstract class InfusionStabilitySurveyMixin {
    @Unique
    private static final TagKey<Block> bloodforge$VOTIVE = TagKey.create(Registries.BLOCK, Bloodforge.id("votive"));

    @ModifyReturnValue(method = "isStabiliser", at = @At("RETURN"))
    private static boolean bloodforge$votive(boolean steadies, Level level, BlockPos pos) {
        return steadies || Feature.VOTIVE_INFUSION.on() && level.hasChunkAt(pos) && level.getBlockState(pos).is(bloodforge$VOTIVE);
    }
}
