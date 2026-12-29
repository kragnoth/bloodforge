package com.kragnoth.bloodforge.metal;

import com.google.common.collect.MapMaker;
import com.kragnoth.bloodforge.Bloodforge;
import net.minecraft.core.registries.Registries;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;
import top.theillusivec4.curios.api.CuriosApi;
import top.theillusivec4.curios.api.SlotResult;

import java.util.Map;

/** Falling with an umbrella: one on the belt opens by itself after a short fall, one held open works at once. Sneaking drops. */
public final class Drift {
    public static final TagKey<Item> UMBRELLAS = TagKey.create(Registries.ITEM, Bloodforge.id("umbrellas"));
    /** Blocks fallen before the belt's opens, so that jumps stay jumps. */
    private static final double OPENS = 2;
    private static final double SINK = -0.1;
    /** Blocks a tick. Any faster and the fall still counts. */
    private static final double SOFT = 0.5;
    // by identity: in a world of one's own the client's and the server's player count as equal
    private static final Map<Player, Fall> FALLS = new MapMaker().weakKeys().makeMap();

    private static final class Fall {
        private double y = Double.NaN;
        private double fallen;
        private boolean open;
    }

    private Drift() {}

    static void register() {
        NeoForge.EVENT_BUS.addListener((PlayerTickEvent.Pre event) -> tick(event.getEntity()));
    }

    /** Whether the umbrella on this player's belt is open. */
    public static boolean open(Player player) {
        Fall fall = FALLS.get(player);
        return fall != null && fall.open;
    }

    public static ItemStack worn(Player player) {
        return ModList.get().isLoaded("curios") ? Belt.umbrella(player) : ItemStack.EMPTY;
    }

    /** Before the player moves: during its tick the server guesses ahead of where the client says the player is. */
    private static void tick(Player player) {
        Fall fall = FALLS.computeIfAbsent(player, p -> new Fall());
        double sunk = Double.isNaN(fall.y) ? 0 : fall.y - player.getY();
        fall.y = player.getY();
        if (player.onGround() || player.isInWater() || player.isInLava() || player.onClimbable() || player.isPassenger() || player.isFallFlying() || player.isSleeping()
                || player.isSpectator() || player.getAbilities().flying || !player.isAlive() || Math.abs(sunk) > 10
                || player.hasEffect(MobEffects.SLOW_FALLING) || player.hasEffect(MobEffects.LEVITATION)) {
            fall.fallen = 0;
            fall.open = false;
            return;
        }
        fall.fallen = sunk < 0 ? 0 : fall.fallen + sunk;
        boolean drops = player.isShiftKeyDown(), was = fall.open;
        fall.open = !drops && fall.fallen > (was ? 0 : OPENS) && !worn(player).isEmpty();
        if (fall.open && !was) player.level().playSound(player, player.blockPosition(), SoundEvents.ARMOR_EQUIP_ELYTRA.value(), SoundSource.PLAYERS, 0.8F, 1.1F);
        if (!fall.open && (drops || !Umbrella.raised(player))) return;
        if (sunk < SOFT) player.resetFallDistance();
        Vec3 motion = player.getDeltaMovement();
        if (motion.y < SINK) player.setDeltaMovement(motion.x, (motion.y + SINK) / 2, motion.z);
    }

    private static final class Belt {
        static ItemStack umbrella(Player player) {
            return CuriosApi.getCuriosInventory(player).flatMap(worn -> worn.findFirstCurio(stack -> stack.is(UMBRELLAS))).map(SlotResult::stack).orElse(ItemStack.EMPTY);
        }
    }
}
