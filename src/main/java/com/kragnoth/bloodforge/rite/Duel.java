package com.kragnoth.bloodforge.rite;

import net.neoforged.neoforge.event.entity.EntityTravelToDimensionEvent;
import net.neoforged.neoforge.event.entity.living.LivingConversionEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.minecraft.world.Difficulty;
import com.breakinblocks.neovitae.client.particle.ColoredParticleOptions;
import com.breakinblocks.neovitae.common.NVSounds;
import com.breakinblocks.neovitae.common.blockentity.AlchemyArrayBlockEntity;
import com.breakinblocks.neovitae.common.particle.NVParticles;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** A fight at an empty chalk circle against armour with no one in it. One per player at a time. */
public abstract class Duel {
    public static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    protected static final int LEASH = 24;
    private static final int PAUSE = 60;
    private static final String FOE = "bloodforge_shadow";
    private static final Map<UUID, Duel> OPEN = new HashMap<>();
    private static boolean registered;

    protected final ServerLevel level;
    protected final BlockPos circle;
    private Mob foe;
    private int pause = PAUSE;

    protected Duel(ServerLevel level, BlockPos circle) {
        this.level = level;
        this.circle = circle.immutable();
    }

    /** Raises the next opponent, or null if the player can't pay for it. */
    protected abstract Mob raise(ServerPlayer player);

    /** True if another fight follows. */
    protected abstract boolean won(ServerPlayer player);

    protected abstract boolean stillOn();

    protected abstract void say(ServerPlayer player, String key);

    static void register() {
        if (registered) return;
        registered = true;
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (OPEN.isEmpty()) return;
            for (UUID id : new ArrayList<>(OPEN.keySet())) {
                Duel duel = OPEN.get(id);
                if (duel.level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive()) duel.tick(player);
                else duel.end(id);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> {
            if (!isFoe(event.getEntity())) return;
            for (var open : List.copyOf(OPEN.entrySet())) {
                Duel duel = open.getValue();
                if (duel.foe != event.getEntity() || !(duel.level.getPlayerByUUID(open.getKey()) instanceof ServerPlayer player)) continue;
                duel.foe = null;
                duel.pause = PAUSE;
                duel.level.playSound(null, duel.circle, NVSounds.ALCHEMY_ARRAY_CRAFT.get(), SoundSource.PLAYERS, 1, 0.8f);
                if (!duel.won(player)) duel.end(open.getKey());
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDropsEvent event) -> {
            if (isFoe(event.getEntity())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LivingExperienceDropEvent event) -> {
            if (isFoe(event.getEntity())) event.setCanceled(true);
        });
        // One left over from a closed world has no one to fight.
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && isFoe(event.getEntity())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((PlayerInteractEvent.EntityInteract event) -> {
            if (isFoe(event.getTarget())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LivingConversionEvent.Pre event) -> {
            if (isFoe(event.getEntity())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((EntityTravelToDimensionEvent event) -> {
            if (isFoe(event.getEntity())) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> OPEN.clear());
    }

    private static boolean isFoe(net.minecraft.world.entity.Entity entity) {
        return entity.getPersistentData().contains(FOE);
    }

    static boolean freeCircle(Level level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof AlchemyArrayBlockEntity array && !array.isActive
                && array.inv.getStackInSlot(0).isEmpty() && array.inv.getStackInSlot(1).isEmpty();
    }

    static boolean peaceful(Level level) {
        return level.getDifficulty() == Difficulty.PEACEFUL;
    }

    static boolean busy(ServerPlayer player, BlockPos circle) {
        return OPEN.containsKey(player.getUUID()) || OPEN.values().stream().anyMatch(duel -> duel.level == player.level() && duel.circle.equals(circle));
    }

    void open(ServerPlayer player) {
        OPEN.put(player.getUUID(), this);
        say(player, "begin");
    }

    private void tick(ServerPlayer player) {
        if (player.level() != level || !player.blockPosition().closerThan(circle, LEASH) || !(level.getBlockEntity(circle) instanceof AlchemyArrayBlockEntity)
                || !stillOn() || foe != null && foe.isRemoved()) {
            say(player, "left");
            end(player.getUUID());
            return;
        }
        if (foe != null) {
            if (foe.getTarget() != player) foe.setTarget(player);
            return;
        }
        if (pause % 5 == 0) {
            level.sendParticles(new ColoredParticleOptions(NVParticles.BLOOD_FLAME.get(), 0x5A2A7A), circle.getX() + 0.5, circle.getY() + 0.2, circle.getZ() + 0.5, 6, 0.4, 0.1, 0.4, 0.02);
        }
        if (--pause > 0) return;
        foe = raise(player);
        if (foe == null) {
            end(player.getUUID());
            return;
        }
        level.addFreshEntity(foe);
        foe.setTarget(player);
        level.playSound(null, circle, NVSounds.ALCHEMY_ARRAY_ACTIVATE.get(), SoundSource.HOSTILE, 1, 0.5f);
    }

    protected Mob empty(ServerPlayer player, Component name, ItemStack[] armour, ItemStack weapon, double health, double damage) {
        Husk body = EntityType.HUSK.create(level, EntitySpawnReason.TRIGGERED);
        body.snapTo(circle.getX() + 0.5, circle.getY(), circle.getZ() + 0.5, player.getYRot() + 180, 0);
        body.getPersistentData().putBoolean(FOE, true);
        body.setBaby(false);
        body.setCanPickUpLoot(false);
        body.setPersistenceRequired();
        body.setSilent(true);
        body.setCustomName(name);
        body.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        for (int i = 0; i < WORN.length; i++) {
            body.setItemSlot(WORN[i], armour[i].copy());
            body.setDropChance(WORN[i], 0);
        }
        body.setItemSlot(EquipmentSlot.MAINHAND, weapon.copyWithCount(1));
        body.setDropChance(EquipmentSlot.MAINHAND, 0);
        body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(health);
        body.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(damage);
        body.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3);
        body.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(LEASH * 2);
        body.setHealth(body.getMaxHealth());
        return body;
    }

    private void end(UUID player) {
        OPEN.remove(player);
        if (foe != null) foe.discard();
    }

    /** The armour a player is fighting, if any. */
    public static List<Mob> foes(UUID player) {
        Duel duel = OPEN.get(player);
        return duel == null || duel.foe == null ? List.of() : List.of(duel.foe);
    }
}
