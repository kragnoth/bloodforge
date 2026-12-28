package com.kragnoth.bloodforge.metal;

import com.breakinblocks.neovitae.api.soul.AnimaTicket;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.item.NVItems;
import com.breakinblocks.neovitae.util.helper.AnimaHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.creativearsenal.content.arsenal.BulletEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDamageEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.living.LivingIncomingDamageEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** Creative Arsenal's cartridges with an alloy tip. A bullet carries its alloy from the gun to whatever it hits. */
public final class AlloyRounds {
    public static final List<String> CALIBERS = List.of("pistol_round", "magnum_round", "rifle_round", "heavy_round");
    private static final String TIP = "bloodforge_tip";
    private static final float FRENZY = 0.35F;
    private static final float CLEANSING = 1.3F;
    private static final float TITHE = 15;
    private static final float REAPED = 0.15F;
    private static final TagKey<EntityType<?>> TAINTED = tag("tainted"), ELDRITCH = tag("eldritch");

    private AlloyRounds() {}

    private static final class Round extends Item {
        final Alloy alloy;

        Round(Alloy alloy, Properties props) {
            super(props);
            this.alloy = alloy;
        }

        @Override
        @SuppressWarnings("deprecation")
        public void appendHoverText(ItemStack stack, TooltipContext context, TooltipDisplay display, Consumer<Component> tooltip, TooltipFlag flag) {
            tooltip.accept(Component.translatable("tooltip.bloodforge.round." + alloy.id()).withStyle(ChatFormatting.GRAY));
        }
    }

    private static TagKey<EntityType<?>> tag(String name) {
        return TagKey.create(Registries.ENTITY_TYPE, Identifier.fromNamespaceAndPath("thaumaturge", name));
    }

    public static void register(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        List<DeferredItem<Round>> rounds = Alloys.ALL.keySet().stream().filter(alloy -> alloy != Alloy.PRIMORDIAL)
                .flatMap(alloy -> CALIBERS.stream().map(caliber -> items.registerItem(alloy.id() + "_" + caliber, props -> new Round(alloy, props)))).toList();
        items.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().identifier().equals(Bloodforge.id("bloodforge")) && Feature.ALLOY_ROUNDS.on()) rounds.forEach(round -> event.accept(round.get()));
        });
        NeoForge.EVENT_BUS.addListener(AlloyRounds::strike);
        NeoForge.EVENT_BUS.addListener(AlloyRounds::struck);
        NeoForge.EVENT_BUS.addListener(AlloyRounds::killed);
    }

    public static void load(Entity bullet, @Nullable Item round) {
        if (round instanceof Round tipped && Feature.ALLOY_ROUNDS.on()) bullet.getPersistentData().putString(TIP, tipped.alloy.id());
    }

    /** A gun remembers one ammo type for all it holds, so a loaded one takes no other tip until it is empty. */
    public static @Nullable Item choose(@Nullable Item chosen, @Nullable Item loaded, boolean empty) {
        return empty || chosen == loaded || !(chosen instanceof Round) && !(loaded instanceof Round) ? chosen : null;
    }

    private static boolean tipped(DamageSource source, Alloy alloy) {
        return source.getDirectEntity() instanceof BulletEntity bullet && alloy.id().equals(bullet.getPersistentData().getStringOr(TIP, ""));
    }

    private static void strike(LivingIncomingDamageEvent event) {
        var target = event.getEntity().typeHolder();
        if (tipped(event.getSource(), Alloy.BLOOD_STEEL) && event.getSource().getEntity() instanceof LivingEntity shooter) {
            event.setAmount(event.getAmount() * (1 + FRENZY * (1 - Math.min(1, shooter.getHealth() / shooter.getMaxHealth()))));
        } else if (tipped(event.getSource(), Alloy.AURIC_THAUMIUM) && (target.is(TAINTED) || target.is(ELDRITCH))) {
            event.setAmount(event.getAmount() * CLEANSING);
        }
    }

    private static void struck(LivingDamageEvent.Post event) {
        int blood = (int) (Math.min(event.getInflictedDamage(), event.getEntity().getMaxHealth()) * TITHE);
        if (blood > 0 && tipped(event.getSource(), Alloy.SANGUINE_THAUMIUM) && event.getSource().getEntity() instanceof ServerPlayer player) {
            AnimaHelper.getAnima(player).add(AnimaTicket.create(blood), Integer.MAX_VALUE);
        }
    }

    private static void killed(LivingDropsEvent event) {
        if (!tipped(event.getSource(), Alloy.VOIDFORGED)) return;
        LivingEntity victim = event.getEntity();
        ItemStack spiritus = new ItemStack(NVItems.RAW_SPIRITUS);
        spiritus.set(NVDataComponents.SPIRITUS_AMOUNT, Math.round(victim.getMaxHealth() * REAPED * 10) / 10.0);
        event.getDrops().add(new ItemEntity(victim.level(), victim.getX(), victim.getY() + 0.5, victim.getZ(), spiritus));
    }
}
