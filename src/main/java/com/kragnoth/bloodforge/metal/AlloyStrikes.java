package com.kragnoth.bloodforge.metal;

import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.projectile.arrow.AbstractArrow;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;

/** What an alloy does to whatever it hits, from a gun or in the hand. */
final class AlloyStrikes {
    private static final float FRENZY = 0.35F;
    private static final float CLEANSING = 1.3F;
    private static final float TITHE = 15;
    private static final float REAPED = 0.15F;
    private static final float WELLSPRING = 0.05F;
    private static final TagKey<EntityType<?>> TAINTED = tag("tainted"), ELDRITCH = tag("eldritch");

    private AlloyStrikes() {}

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("thaumaturge", name));
    }

    static void register() {
        NeoForge.EVENT_BUS.addListener(AlloyStrikes::strike);
        NeoForge.EVENT_BUS.addListener(AlloyStrikes::struck);
        NeoForge.EVENT_BUS.addListener(AlloyStrikes::killed);
    }

    private static boolean by(DamageSource source, Alloy alloy) {
        if (!alloy.available()) return false;
        if (Feature.ALLOY_ROUNDS.available() && AlloyRounds.tipped(source, alloy)) return true;
        if (!Feature.ALLOY_GEAR.on()) return false;
        // a thrown spear hits with itself, whatever is in the hand by then
        if (source.getDirectEntity() instanceof AbstractArrow thrown) return thrown.getWeaponItem() != null && thrown.getWeaponItem().is(AlloyGear.tag(alloy));
        return source.getDirectEntity() instanceof LivingEntity holder && holder == source.getEntity()
                && holder.getMainHandItem().is(AlloyGear.tag(alloy));
    }

    private static void strike(LivingIncomingDamageEvent event) {
        var target = event.getEntity().typeHolder();
        if (by(event.getSource(), Alloy.BLOOD_STEEL) && event.getSource().getEntity() instanceof LivingEntity attacker) {
            event.setAmount(event.getAmount() * (1 + FRENZY * (1 - Math.min(1, attacker.getHealth() / attacker.getMaxHealth()))));
        } else if (by(event.getSource(), Alloy.AURIC_THAUMIUM) && (target.is(TAINTED) || target.is(ELDRITCH))) {
            event.setAmount(event.getAmount() * CLEANSING);
        }
    }

    private static void struck(LivingDamageEvent.Post event) {
        float damage = Math.min(event.getInflictedDamage(), event.getEntity().getMaxHealth());
        if (damage <= 0) return;
        if (by(event.getSource(), Alloy.SANGUINE_THAUMIUM) && event.getSource().getEntity() instanceof ServerPlayer player) {
            Vitae.pay(player, (int) (damage * TITHE));
        } else if (by(event.getSource(), Alloy.PRIMORDIAL)) {
            Vis.release(event.getSource().getEntity(), damage * WELLSPRING);
        }
    }

    private static void killed(LivingDropsEvent event) {
        if (by(event.getSource(), Alloy.VOIDFORGED)) Vitae.reap(event);
    }

    private static final class Vitae {
        static void pay(ServerPlayer player, int blood) {
            if (blood > 0) AnimaHelper.getAnima(player).add(AnimaTicket.create(blood), Integer.MAX_VALUE);
        }

        static void reap(LivingDropsEvent event) {
            LivingEntity victim = event.getEntity();
            ItemStack spiritus = new ItemStack(NVItems.RAW_SPIRITUS);
            spiritus.set(NVDataComponents.SPIRITUS_AMOUNT, Math.round(victim.getMaxHealth() * REAPED * 10) / 10.0);
            event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY() + 0.5, victim.getZ(), spiritus));
        }
    }

    private static final class Vis {
        static void release(net.minecraft.world.entity.Entity holder, float vis) {
            if (AuraHelper.canAcceptVis(holder.level(), holder.blockPosition(), vis)) AuraHelper.addVis(holder.level(), holder.blockPosition(), vis);
        }
    }
}
