package com.kragnoth.bloodforge.rite;

import com.breakinblocks.neovitae.client.particle.ColoredParticleOptions;
import com.breakinblocks.neovitae.common.NVSounds;
import com.breakinblocks.neovitae.common.blockentity.AlchemyArrayBlockEntity;
import com.breakinblocks.neovitae.common.datacomponent.SpiritusType;
import com.breakinblocks.neovitae.common.particle.NVParticles;
import com.breakinblocks.neovitae.spiritus.SpiritusHelper;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.leclowndu93150.thaumaturge.content.warp.WarpLedger;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Husk;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.DyedItemColor;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.EntityJoinLevelEvent;
import net.neoforged.neoforge.event.entity.living.LivingDeathEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingExperienceDropEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.event.server.ServerStoppedEvent;
import net.neoforged.neoforge.event.tick.ServerTickEvent;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;

/** At an empty chalk circle, fight your own shadow once for each stage of warp you want to be rid of. */
public final class Confession {
    /** Where Thaumaturge's warp gets worse. Each fight brings it down to the next mark. */
    private static final int[] MARKS = {50, 25, 10, 0};
    private static final int SPIRITUS = 10;
    private static final int PAUSE = 60;
    private static final int LEASH = 24;
    private static final String SHADOW = "bloodforge_shadow";
    private static final EquipmentSlot[] WORN = {EquipmentSlot.HEAD, EquipmentSlot.CHEST, EquipmentSlot.LEGS, EquipmentSlot.FEET};
    private static final Item[] RAGS = {Items.LEATHER_HELMET, Items.LEATHER_CHESTPLATE, Items.LEATHER_LEGGINGS, Items.LEATHER_BOOTS};

    private static final Map<UUID, Confession> OPEN = new HashMap<>();

    private final ServerLevel level;
    private final BlockPos circle;
    private Mob shadow;
    private int fights;
    private int pause = PAUSE;

    private Confession(ServerLevel level, BlockPos circle) {
        this.level = level;
        this.circle = circle;
    }

    public static void register() {
        NeoForge.EVENT_BUS.addListener(Confession::begin);
        NeoForge.EVENT_BUS.addListener((ServerTickEvent.Post event) -> {
            if (OPEN.isEmpty()) return;
            for (UUID id : new ArrayList<>(OPEN.keySet())) {
                Confession rite = OPEN.get(id);
                if (rite.level.getPlayerByUUID(id) instanceof ServerPlayer player && player.isAlive()) rite.tick(player);
                else rite.end(id);
            }
        });
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, (LivingDeathEvent event) -> {
            for (var open : List.copyOf(OPEN.entrySet())) {
                if (open.getValue().shadow == event.getEntity() && open.getValue().level.getPlayerByUUID(open.getKey()) instanceof ServerPlayer player) open.getValue().won(player);
            }
        });
        NeoForge.EVENT_BUS.addListener((LivingDropsEvent event) -> {
            if (event.getEntity().getPersistentData().contains(SHADOW)) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((LivingExperienceDropEvent event) -> {
            if (event.getEntity().getPersistentData().contains(SHADOW)) event.setCanceled(true);
        });
        // A shadow left over from a closed world has no one to fight.
        NeoForge.EVENT_BUS.addListener((EntityJoinLevelEvent event) -> {
            if (event.loadedFromDisk() && event.getEntity().getPersistentData().contains(SHADOW)) event.setCanceled(true);
        });
        NeoForge.EVENT_BUS.addListener((ServerStoppedEvent event) -> OPEN.clear());
    }

    private static int removable(ServerPlayer player) {
        var warp = WarpLedger.state(player);
        return warp.get(WarpType.NORMAL) + warp.get(WarpType.TEMPORARY);
    }

    private static int target(int warp) {
        for (int mark : MARKS) {
            if (mark < warp) return mark;
        }
        return 0;
    }

    private static void begin(PlayerInteractEvent.RightClickBlock event) {
        Player who = event.getEntity();
        if (!who.isSecondaryUseActive() || !Feature.CONFESSION_CIRCLE.on() || !SpiritusHelper.hasSpiritus(event.getItemStack())
                || !(event.getLevel().getBlockEntity(event.getPos()) instanceof AlchemyArrayBlockEntity array)
                || array.isActive || !array.inv.getStackInSlot(0).isEmpty() || !array.inv.getStackInSlot(1).isEmpty()) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
        if (!(who instanceof ServerPlayer player) || OPEN.containsKey(player.getUUID())) return;
        if (removable(player) == 0) {
            say(player, "nothing");
        } else if (SpiritusHelper.getSpiritus(event.getItemStack(), SpiritusType.RAW) < SPIRITUS) {
            say(player, "spiritus");
        } else {
            OPEN.put(player.getUUID(), new Confession(player.level(), event.getPos().immutable()));
            say(player, "begin");
        }
    }

    private static void say(ServerPlayer player, String key) {
        player.sendOverlayMessage(Component.translatable("message.bloodforge.confession." + key));
    }

    private void tick(ServerPlayer player) {
        boolean here = player.level() == level && player.blockPosition().closerThan(circle, LEASH);
        if (!here || !(level.getBlockEntity(circle) instanceof AlchemyArrayBlockEntity) || !Feature.CONFESSION_CIRCLE.on() || shadow != null && shadow.isRemoved()) {
            say(player, "left");
            end(player.getUUID());
            return;
        }
        if (shadow != null) {
            if (shadow.getTarget() != player) shadow.setTarget(player);
            return;
        }
        if (pause % 5 == 0) {
            level.sendParticles(new ColoredParticleOptions(NVParticles.BLOOD_FLAME.get(), 0x5A2A7A), circle.getX() + 0.5, circle.getY() + 0.2, circle.getZ() + 0.5, 6, 0.4, 0.1, 0.4, 0.02);
        }
        if (--pause > 0) return;
        if (!pay(player)) {
            say(player, "spiritus");
            end(player.getUUID());
            return;
        }
        shadow = cast(player);
        level.playSound(null, circle, NVSounds.ALCHEMY_ARRAY_ACTIVATE.get(), SoundSource.HOSTILE, 1, 0.5f);
    }

    private static boolean pay(ServerPlayer player) {
        for (int slot = 0; slot < player.getInventory().getContainerSize(); slot++) {
            ItemStack gem = player.getInventory().getItem(slot);
            if (SpiritusHelper.getSpiritus(gem, SpiritusType.RAW) < SPIRITUS) continue;
            SpiritusHelper.drainSpiritus(gem, SpiritusType.RAW, SPIRITUS, true);
            return true;
        }
        return false;
    }

    /** Your armour and weapon with no one in them. */
    private Mob cast(ServerPlayer player) {
        Husk body = EntityType.HUSK.create(level, EntitySpawnReason.TRIGGERED);
        body.snapTo(circle.getX() + 0.5, circle.getY(), circle.getZ() + 0.5, player.getYRot() + 180, 0);
        body.getPersistentData().putBoolean(SHADOW, true);
        body.setBaby(false);
        body.setCanPickUpLoot(false);
        body.setPersistenceRequired();
        body.setSilent(true);
        body.setCustomName(Component.translatable("entity.bloodforge.shadow", player.getDisplayName()));
        body.addEffect(new MobEffectInstance(MobEffects.INVISIBILITY, MobEffectInstance.INFINITE_DURATION, 0, false, false));
        for (int i = 0; i < WORN.length; i++) {
            ItemStack worn = player.getItemBySlot(WORN[i]).copy();
            if (worn.isEmpty()) {
                worn = new ItemStack(RAGS[i]);
                worn.set(DataComponents.DYED_COLOR, new DyedItemColor(0x120C18));
            }
            body.setItemSlot(WORN[i], worn);
            body.setDropChance(WORN[i], 0);
        }
        body.setItemSlot(EquipmentSlot.MAINHAND, player.getMainHandItem().copyWithCount(1));
        body.setDropChance(EquipmentSlot.MAINHAND, 0);
        body.getAttribute(Attributes.MAX_HEALTH).setBaseValue(30 + 10 * fights);
        body.getAttribute(Attributes.ATTACK_DAMAGE).setBaseValue(4 + fights);
        body.getAttribute(Attributes.MOVEMENT_SPEED).setBaseValue(0.3);
        body.getAttribute(Attributes.FOLLOW_RANGE).setBaseValue(LEASH * 2);
        body.setHealth(body.getMaxHealth());
        level.addFreshEntity(body);
        body.setTarget(player);
        fights++;
        return body;
    }

    private void won(ServerPlayer player) {
        shadow = null;
        pause = PAUSE;
        var warp = WarpLedger.state(player);
        int total = warp.total();
        int remove = Math.min(total - target(total), removable(player));
        int temporary = Math.min(remove, warp.get(WarpType.TEMPORARY));
        WarpLedger.change(player, -temporary, WarpType.TEMPORARY);
        WarpLedger.change(player, temporary - remove, WarpType.NORMAL);
        level.playSound(null, circle, NVSounds.ALCHEMY_ARRAY_CRAFT.get(), SoundSource.PLAYERS, 1, 0.8f);
        if (removable(player) == 0) {
            say(player, "done");
            end(player.getUUID());
        } else {
            say(player, "stage");
        }
    }

    private void end(UUID player) {
        OPEN.remove(player);
        if (shadow != null) shadow.discard();
    }

    /** The shadow a player is fighting, if any. */
    public static List<Mob> shadows(UUID player) {
        Confession rite = OPEN.get(player);
        return rite == null || rite.shadow == null ? List.of() : List.of(rite.shadow);
    }
}
