package com.kragnoth.bloodforge.links;

import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.datamap.EntitySacrificeHelper;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.rite.Nearby;
import com.mojang.serialization.Codec;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.block.grinder.GrinderService;
import dev.blightworks.block.grinder.GrinderUpgrades;
import dev.blightworks.item.GrinderUpgradeItem;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.attachment.AttachmentType;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.entity.living.LivingDropsEvent;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** Fitted to a Grinder Head, it sends a kill's blood to an altar nearby in place of the loot. */
public final class BloodArbor {
    private static final int RANGE = 8;
    private static final int SHARE = 4;
    private static DeferredItem<Item> item;
    private static DeferredHolder<AttachmentType<?>, AttachmentType<Boolean>> fitted;

    private BloodArbor() {}

    public static void register(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        item = items.registerSimpleItem("blood_arbor");
        items.register(modBus);
        DeferredRegister<AttachmentType<?>> attachments = DeferredRegister.create(NeoForgeRegistries.Keys.ATTACHMENT_TYPES, Bloodforge.MOD_ID);
        fitted = attachments.register("blood_arbor", () -> AttachmentType.builder(() -> false).serialize(Codec.BOOL.fieldOf("fitted")).build());
        attachments.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().identifier().equals(Bloodforge.id("bloodforge")) && Feature.BLOOD_ARBOR.on()) event.accept(item);
        });
        NeoForge.EVENT_BUS.addListener(BloodArbor::use);
        NeoForge.EVENT_BUS.addListener(BloodArbor::drain);
    }

    public static boolean isFitted(GrinderHeadBlockEntity head) {
        return head.getExistingData(fitted).orElse(false);
    }

    private static void fit(GrinderHeadBlockEntity head, boolean on) {
        head.setData(fitted, on);
        head.setChanged();
    }

    private static void use(PlayerInteractEvent.RightClickBlock event) {
        if (!(event.getLevel().getBlockEntity(event.getPos()) instanceof GrinderHeadBlockEntity head)) return;
        Player player = event.getEntity();
        ItemStack held = event.getItemStack();
        boolean fits = held.is(item.get()) && Feature.BLOOD_ARBOR.on() && !isFitted(head) && head.upgrades().module() == GrinderUpgrades.Module.NONE;
        boolean removes = isFitted(head) && held.isEmpty() && player.isSecondaryUseActive() && player.getOffhandItem().isEmpty();
        boolean replaces = isFitted(head) && held.getItem() instanceof GrinderUpgradeItem upgrade && upgrade.on(GrinderUpgrades.NONE).module() != GrinderUpgrades.Module.NONE;
        if (!fits && !removes && !replaces) return;
        if (!event.getLevel().isClientSide()) {
            fit(head, fits);
            if (fits) held.consume(1, player);
            else player.getInventory().placeItemBackInInventory(new ItemStack(item.get()));
            event.getLevel().playSound(null, event.getPos(), SoundEvents.SMITHING_TABLE_USE, SoundSource.BLOCKS, 0.6f, 1.2f);
        }
        if (replaces) return;
        event.setCanceled(true);
        event.setCancellationResult(InteractionResult.SUCCESS);
    }

    public static void spill(GrinderHeadBlockEntity head) {
        if (head.getLevel() == null || head.getLevel().isClientSide() || !isFitted(head)) return;
        fit(head, false);
        Block.popResource(head.getLevel(), head.getBlockPos(), new ItemStack(item.get()));
    }

    /** The grinder's fake player stands in the head that just struck. */
    private static void drain(LivingDropsEvent event) {
        LivingEntity victim = event.getEntity();
        if (!Feature.BLOOD_ARBOR.on() || !(victim.level() instanceof ServerLevel level) || !GrinderService.isGrinder(event.getSource().getEntity())
                || !(level.getBlockEntity(event.getSource().getEntity().blockPosition()) instanceof GrinderHeadBlockEntity head) || !isFitted(head)) return;
        int blood = EntitySacrificeHelper.calculateEV(victim, victim.getMaxHealth()) / SHARE;
        if (blood <= 0) return;
        for (AraVitaeTile altar : Nearby.blockEntities(level, head.getBlockPos(), RANGE, AraVitaeTile.class)) {
            if (altar.getMainTank() >= altar.getMainCapacity()) continue;
            altar.addSacrificeEV(blood, true);
            event.getDrops().clear();
            level.sendParticles(new DustParticleOptions(0xAA0000, 1), victim.getX(), victim.getY() + 0.5, victim.getZ(), 12, 0.3, 0.3, 0.3, 0);
            return;
        }
    }
}
