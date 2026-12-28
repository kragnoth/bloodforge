package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.Bloodforge;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealType;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Without Cog & Cultivar the seals do nothing, but must still exist: one unknown seal makes Thaumaturge drop every seal in its chunk. */
public final class RestingSeals {
    private RestingSeals() {}

    private static final class Resting implements ISealBehavior {
        @Override
        public void tick(ServerLevel level, ISealEntity seal) {}

        @Override
        public boolean completeTask(ServerLevel level, ISealEntity seal, IGolemAPI golem, Task task) {
            task.end();
            return true;
        }

        @Override
        public boolean canPerform(ISealEntity seal, IGolemAPI golem, Task task) {
            return false;
        }
    }

    public static void register(IEventBus modBus) {
        var seals = DeferredRegister.create(SealType.REGISTRY_KEY, Bloodforge.MOD_ID);
        seals.register("gardener", () -> SealType.builder(Resting::new).area().build());
        seals.register("breeder", () -> SealType.builder(Resting::new).area().build());
        seals.register(modBus);
    }
}
