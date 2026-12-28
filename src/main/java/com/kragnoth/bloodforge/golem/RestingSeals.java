package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.Bloodforge;
import com.leclowndu93150.thaumaturge.api.golems.IGolemAPI;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealBehavior;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealFilterMode;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealType;
import com.leclowndu93150.thaumaturge.api.golems.tasks.Task;
import com.leclowndu93150.thaumaturge.content.golem.ItemSealPlacer;
import com.mojang.serialization.MapCodec;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.List;

/** Without Cog & Cultivar the seals do nothing, but must still exist: one unknown seal makes Thaumaturge drop every seal in its chunk. */
public final class RestingSeals {
    private RestingSeals() {}

    /** Carries the Breeder's saved frames along, so they're still there when the mod comes back. */
    private record Resting(List<BlockPos> frames) implements ISealBehavior {
        static final MapCodec<Resting> CODEC = BlockPos.CODEC.listOf().optionalFieldOf("frames", List.of()).xmap(Resting::new, Resting::frames);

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
        var items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        var seals = DeferredRegister.create(SealType.REGISTRY_KEY, Bloodforge.MOD_ID);
        for (String name : List.of("gardener", "breeder")) {
            var placer = items.registerItem("seal_" + name, props -> new ItemSealPlacer(Bloodforge.id(name), props));
            seals.register(name, () -> SealType.builder(() -> new Resting(List.of())).persistent(Resting.CODEC, Resting.class)
                    .filter(9, SealFilterMode.PLAIN).area().settings(name.equals("gardener") ? FarmSettings.GARDENER : FarmSettings.BREEDER).placer(placer).build());
        }
        items.register(modBus);
        seals.register(modBus);
    }
}
