package com.kragnoth.bloodforge;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.advancements.critereon.ContextAwarePredicate;
import net.minecraft.advancements.critereon.EntityPredicate;
import net.minecraft.advancements.critereon.SimpleCriterionTrigger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.AABB;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Optional;

/** The advancement trigger {@code bloodforge:deed}, for what leaves no item behind. */
public final class Deeds extends SimpleCriterionTrigger<Deeds.Instance> {
    private static final Deeds TRIGGER = new Deeds();
    private static final int RANGE = 16;

    public record Instance(Optional<ContextAwarePredicate> player, String deed) implements SimpleInstance {
        static final Codec<Instance> CODEC = RecordCodecBuilder.create(i -> i.group(
                EntityPredicate.ADVANCEMENT_CODEC.optionalFieldOf("player").forGetter(Instance::player),
                Codec.STRING.fieldOf("deed").forGetter(Instance::deed)).apply(i, Instance::new));
    }

    private Deeds() {}

    static void register(IEventBus modBus) {
        var triggers = DeferredRegister.create(Registries.TRIGGER_TYPE, Bloodforge.MOD_ID);
        triggers.register("deed", () -> TRIGGER);
        triggers.register(modBus);
    }

    @Override
    public Codec<Instance> codec() {
        return Instance.CODEC;
    }

    public static void done(ServerPlayer player, String deed) {
        TRIGGER.trigger(player, instance -> instance.deed.equals(deed));
    }

    /** For machines, which don't know who they work for. */
    public static void near(Level level, BlockPos pos, String deed) {
        if (!(level instanceof ServerLevel server)) return;
        AABB area = new AABB(pos).inflate(RANGE);
        for (ServerPlayer player : server.players()) {
            if (!player.isSpectator() && area.contains(player.position())) done(player, deed);
        }
    }
}
