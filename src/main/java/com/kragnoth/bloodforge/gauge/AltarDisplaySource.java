package com.kragnoth.bloodforge.gauge;

import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.blockentity.NVTiles;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.api.behaviour.display.DisplaySource;
import com.simibubi.create.api.registry.CreateRegistries;
import com.simibubi.create.content.redstone.displayLink.DisplayLinkContext;
import com.simibubi.create.content.redstone.displayLink.source.PercentOrProgressBarDisplaySource;
import com.simibubi.create.foundation.gui.ModularGuiLineBuilder;
import com.simibubi.create.foundation.utility.CreateLang;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.server.level.ServerLevel;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.registries.RegisterEvent;
import org.jspecify.annotations.Nullable;

import java.util.List;

public abstract class AltarDisplaySource extends PercentOrProgressBarDisplaySource {
    private final List<String> formats;

    private AltarDisplaySource(String... formats) {
        this.formats = List.of(formats);
    }

    public static void register(IEventBus modBus) {
        DisplaySource blood = new Blood(), crafting = new Crafting();
        modBus.addListener((RegisterEvent event) -> {
            event.register(CreateRegistries.DISPLAY_SOURCE, Bloodforge.id("altar_blood"), () -> blood);
            event.register(CreateRegistries.DISPLAY_SOURCE, Bloodforge.id("altar_crafting"), () -> crafting);
        });
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            DisplaySource.BY_BLOCK_ENTITY.add(NVTiles.ARA_VITAE_TYPE.get(), blood);
            DisplaySource.BY_BLOCK_ENTITY.add(NVTiles.ARA_VITAE_TYPE.get(), crafting);
        }));
    }

    protected abstract float level(AraVitaeTile altar, ServerLevel level);

    protected String format(DisplayLinkContext context) {
        return formats.get(Math.clamp(context.sourceConfig().getIntOr("Mode", 0), 0, formats.size() - 1));
    }

    // Switched off, the sources stay registered but blank: a link drops a source that's gone, and its settings with it.
    @Override
    protected @Nullable Float getProgress(DisplayLinkContext context) {
        return Feature.ALTAR_GAUGE.on() && context.level() instanceof ServerLevel level && context.getSourceBlockEntity() instanceof AraVitaeTile altar
                ? level(altar, level) : null;
    }

    @Override
    protected boolean progressBarActive(DisplayLinkContext context) {
        return format(context).equals("progress_bar");
    }

    @Override
    protected boolean allowsLabeling(DisplayLinkContext context) {
        return true;
    }

    @Override
    public int getPassiveRefreshTicks() {
        return 20;
    }

    @Override
    public void initConfigurationWidgets(DisplayLinkContext context, ModularGuiLineBuilder builder, boolean isFirstLine) {
        super.initConfigurationWidgets(context, builder, isFirstLine);
        if (isFirstLine) return;
        List<Component> options = formats.stream().<Component>map(AltarDisplaySource::text).toList();
        builder.addSelectionScrollInput(0, 120, (input, label) -> input.forOptions(options).titled(text("display")), "Mode");
    }

    private static MutableComponent text(String key) {
        return Component.translatable("bloodforge.display_source.altar." + key);
    }

    private static final class Blood extends AltarDisplaySource {
        Blood() {
            super("amount", "percent", "progress_bar");
        }

        @Override
        protected float level(AraVitaeTile altar, ServerLevel level) {
            return altar.getMainCapacity() > 0 ? (float) altar.getMainTank() / altar.getMainCapacity() : 0;
        }

        @Override
        protected MutableComponent formatNumeric(DisplayLinkContext context, Float level) {
            return format(context).equals("amount") && context.getSourceBlockEntity() instanceof AraVitaeTile altar
                    ? CreateLang.number(altar.getMainTank()).text(" mB").component() : super.formatNumeric(context, level);
        }
    }

    private static final class Crafting extends AltarDisplaySource {
        Crafting() {
            super("percent", "progress_bar");
        }

        @Override
        protected float level(AraVitaeTile altar, ServerLevel level) {
            return AltarWork.of(level, altar).progress(altar);
        }
    }
}
