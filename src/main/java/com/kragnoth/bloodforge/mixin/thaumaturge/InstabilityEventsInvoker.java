package com.kragnoth.bloodforge.mixin.thaumaturge;

import com.leclowndu93150.thaumaturge.content.infusion.InstabilityEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(InstabilityEvents.class)
interface InstabilityEventsInvoker {
    @Invoker("grantInstabilityResearch")
    static void bloodforge$teach(ServerLevel level, BlockPos matrix) {
        throw new AssertionError();
    }
}
