package com.kragnoth.bloodforge.metal;

import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.NVSounds;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.leclowndu93150.thaumaturge.api.aura.AuraHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpHelper;
import com.leclowndu93150.thaumaturge.api.warp.WarpType;
import com.mojang.serialization.Codec;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import com.titammods.hephaestus_armory.armor.ArmorEffects;
import com.titammods.hephaestus_tools.effect.EffectContext;
import com.titammods.hephaestus_tools.effect.EffectRegistries;
import com.titammods.hephaestus_tools.effect.EffectScale;
import com.titammods.hephaestus_tools.effect.HitDetails;
import com.titammods.hephaestus_tools.effect.LevelValue;
import com.titammods.hephaestus_tools.effect.ToolEffect;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.EquipmentSlotGroup;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Equipable;
import net.minecraft.world.item.ItemStack;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.Collection;

/** Effects the alloys' traits are built from. The traits themselves are datapack files. */
public final class Traits {
    private Traits() {}

    public static void register(IEventBus modBus) {
        var effects = DeferredRegister.create(EffectRegistries.EFFECTS.key(), Bloodforge.MOD_ID);
        var scales = DeferredRegister.create(EffectRegistries.SCALES.key(), Bloodforge.MOD_ID);
        scales.register("missing_health", () -> MissingHealth.CODEC);
        effects.register("attribute", () -> Bonus.CODEC);
        if (ModList.get().isLoaded("thaumaturge")) {
            effects.register("release_vis", () -> ReleaseVis.CODEC);
            effects.register("ease_warp", () -> EaseWarp.CODEC);
            effects.register("warping_kills", () -> WarpingKills.CODEC);
        }
        if (ModList.get().isLoaded("neovitae")) {
            effects.register("reap_spiritus", () -> ReapSpiritus.CODEC);
            effects.register("tithe", () -> Tithe.CODEC);
        }
        effects.register(modBus);
        scales.register(modBus);
        if (ModList.get().isLoaded("hephaestus_armory")) NeoForge.EVENT_BUS.addListener(Traits::wornBonuses);
    }

    private static void wornBonuses(ItemAttributeModifierEvent event) {
        ItemStack stack = event.getItemStack();
        var worn = Equipable.get(stack);
        if (worn == null || !ArmorEffects.isActive(stack)) return;
        for (var active : ArmorEffects.collect(stack)) {
            if (!(active.effect() instanceof Bonus bonus)) continue;
            BuiltInRegistries.ATTRIBUTE.getHolder(bonus.attribute).ifPresent(attribute -> event.addModifier(attribute,
                    new AttributeModifier(Bloodforge.id(worn.getEquipmentSlot().getName() + "/" + bonus.attribute.getPath()), bonus.amount.get(active.level()), AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.bySlot(worn.getEquipmentSlot())));
        }
    }

    /** 0 at full health, close to 1 near death. */
    private record MissingHealth() implements EffectScale {
        static final MapCodec<MissingHealth> CODEC = MapCodec.unit(new MissingHealth());

        @Override
        public MapCodec<MissingHealth> codec() {
            return CODEC;
        }

        @Override
        public float value(EffectContext context) {
            return 1 - Math.min(1, context.holder().getHealth() / context.holder().getMaxHealth());
        }
    }

    private record Bonus(ResourceLocation attribute, LevelValue amount) implements ToolEffect {
        static final MapCodec<Bonus> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                ResourceLocation.CODEC.fieldOf("attribute").forGetter(Bonus::attribute),
                LevelValue.CODEC.fieldOf("amount").forGetter(Bonus::amount)).apply(i, Bonus::new));

        @Override
        public MapCodec<Bonus> codec() {
            return CODEC;
        }
    }

    private record ReleaseVis(LevelValue perDamage) implements ToolEffect {
        static final MapCodec<ReleaseVis> CODEC = LevelValue.CODEC.fieldOf("per_damage").xmap(ReleaseVis::new, ReleaseVis::perDamage);

        @Override
        public MapCodec<ReleaseVis> codec() {
            return CODEC;
        }

        @Override
        public void afterHit(EffectContext context, HitDetails hit, int level) {
            if (context.level().isClientSide()) return;
            float vis = (float) (hit.damage() * perDamage.get(level));
            var pos = context.holder().blockPosition();
            if (vis > 0 && AuraHelper.canAcceptVis(context.level(), pos, vis)) AuraHelper.addVis(context.level(), pos, vis);
        }
    }

    /** Blood for the damage dealt, but none for more than the target's whole health. */
    private record Tithe(LevelValue perDamage) implements ToolEffect {
        static final MapCodec<Tithe> CODEC = LevelValue.CODEC.fieldOf("per_damage").xmap(Tithe::new, Tithe::perDamage);

        @Override
        public MapCodec<Tithe> codec() {
            return CODEC;
        }

        @Override
        public void afterHit(EffectContext context, HitDetails hit, int level) {
            if (!(context.holder() instanceof ServerPlayer player) || context.target() == null) return;
            int blood = (int) (Math.min(hit.damage(), context.target().getMaxHealth()) * perDamage.get(level));
            if (blood <= 0) return;
            AnimaHelper.getAnima(player).add(AnimaTicket.create(blood), Integer.MAX_VALUE);
            player.level().playSound(null, player.blockPosition(), NVSounds.BLOOD_SIPHON.get(), SoundSource.PLAYERS, 0.3f, 1);
        }
    }

    private record EaseWarp(int ticks) implements ToolEffect {
        static final MapCodec<EaseWarp> CODEC = Codec.intRange(1, 1_000_000).fieldOf("ticks").xmap(EaseWarp::new, EaseWarp::ticks);

        @Override
        public MapCodec<EaseWarp> codec() {
            return CODEC;
        }

        @Override
        public void wornTick(EffectContext context, int level) {
            if (context.holder() instanceof ServerPlayer player && player.tickCount % ticks == 0 && WarpHelper.getWarp(player).get(WarpType.TEMPORARY) > 0) {
                WarpHelper.addWarp(player, -1, WarpType.TEMPORARY);
            }
        }
    }

    private record WarpingKills(float chance) implements ToolEffect {
        static final MapCodec<WarpingKills> CODEC = Codec.floatRange(0, 1).fieldOf("chance").xmap(WarpingKills::new, WarpingKills::chance);

        @Override
        public MapCodec<WarpingKills> codec() {
            return CODEC;
        }

        @Override
        public void modifyKillDrops(EffectContext context, LivingEntity victim, Collection<ItemEntity> drops, int level) {
            if (context.holder() instanceof ServerPlayer player && player.getRandom().nextFloat() < chance) WarpHelper.addWarp(player, 1, WarpType.TEMPORARY);
        }
    }

    private record ReapSpiritus(LevelValue perHealth) implements ToolEffect {
        static final MapCodec<ReapSpiritus> CODEC = LevelValue.CODEC.fieldOf("per_health").xmap(ReapSpiritus::new, ReapSpiritus::perHealth);

        @Override
        public MapCodec<ReapSpiritus> codec() {
            return CODEC;
        }

        @Override
        public void modifyKillDrops(EffectContext context, LivingEntity victim, Collection<ItemEntity> drops, int level) {
            if (context.level().isClientSide()) return;
            ItemStack spiritus = new ItemStack(NVItems.RAW_SPIRITUS);
            spiritus.set(NVDataComponents.SPIRITUS_AMOUNT, Math.round(victim.getMaxHealth() * perHealth.get(level) * 10) / 10.0);
            drops.add(new ItemEntity(context.level(), victim.getX(), victim.getY() + 0.5, victim.getZ(), spiritus));
        }
    }
}
