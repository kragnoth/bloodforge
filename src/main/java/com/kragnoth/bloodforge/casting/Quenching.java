package com.kragnoth.bloodforge.casting;

import com.kragnoth.bloodforge.Deeds;
import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.mojang.serialization.Codec;
import com.titammods.common.blockentities.BasinBlockEntity;
import com.titammods.common.blockentities.TableBlockEntity;
import com.titammods.hephaestus_tools.api.HephaestusToolsApi;
import com.titammods.hephaestus_tools.api.ToolsExtension;
import com.titammods.hephaestus_tools.api.event.ToolTraitTooltipEvent;
import com.titammods.hephaestus_tools.tools.modifier.ModifierEffect;
import com.titammods.hephaestus_tools.tools.nbt.ToolConstructionData.ModifierEntry;
import com.titammods.hephaestus_tools.tools.nbt.ToolConstructionData;
import com.titammods.hephaestus_tools.tools.nbt.ToolStack;
import com.titammods.hephaestus_tools.tools.part.ToolPartItem;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.registries.DeferredRegister;

import java.util.ArrayList;
import java.util.List;
import java.util.function.BiConsumer;

/** Blood poured over a cooling cast sets it at once. Tool parts come out harder, and tools remember how many they were built from. */
public final class Quenching {
    private static final DeferredRegister.DataComponents COMPONENTS = DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, Bloodforge.MOD_ID);
    private static final TagKey<Fluid> BLOOD = TagKey.create(Registries.FLUID, Bloodforge.id("quenching_blood"));
    private static final Identifier MODIFIER = Bloodforge.id("blood_quenched");
    private static final int COST = 100;
    private static final float DAMAGE = 0.25f;
    private static final float MINING_SPEED = 0.03f;

    public static final DataComponentType<Boolean> QUENCHED = DataComponentType.<Boolean>builder().persistent(Codec.BOOL).networkSynchronized(ByteBufCodecs.BOOL).build();

    private Quenching() {}

    public static void register(IEventBus modBus) {
        COMPONENTS.register("blood_quenched", () -> QUENCHED);
        COMPONENTS.register(modBus);
        if (ModList.get().isLoaded("hephaestus_tools")) Tools.register();
    }

    /** Blood used, or 0 when nothing here is cooling. */
    static int quench(Level level, BlockPos pos, FluidStack fluid, boolean simulate) {
        if (!fluid.is(BLOOD) || fluid.getAmount() < COST) return 0;
        switch (level.getBlockEntity(pos)) {
            case TableBlockEntity table when table.renderTimer == 0 && table.isCooling() -> {
                if (simulate) return COST;
                table.coolingTime = Integer.MAX_VALUE - 1;
                table.tick();
                if (ModList.get().isLoaded("hephaestus_tools")) Tools.mark(table.renderResult);
                table.renderTimer = Math.min(table.renderTimer, 1);
            }
            case BasinBlockEntity basin when basin.isCooling() -> {
                if (simulate) return COST;
                basin.coolingTime = Integer.MAX_VALUE - 1;
                basin.tick();
            }
            case null, default -> {
                return 0;
            }
        }
        Deeds.near(level, pos, "quenched");
        level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.6f, 0.8f);
        return COST;
    }

    public static final class Tools {
        static void register() {
            HephaestusToolsApi.register(new ToolsExtension() {
                @Override
                public void modifierEffects(BiConsumer<Identifier, ModifierEffect> out) {
                    out.accept(MODIFIER, (stats, level) -> {
                        if (!Feature.BLOOD_QUENCHING.on()) return;
                        stats.addAttackDamage(DAMAGE * level);
                        stats.multiplyMiningSpeed(MINING_SPEED * level);
                    });
                }
            });
            NeoForge.EVENT_BUS.addListener((ToolTraitTooltipEvent event) -> {
                int level = level(event.getStack());
                if (level > 0) event.add(Component.translatable("tooltip.bloodforge.quenched.tool", level).withStyle(ChatFormatting.DARK_RED));
            });
            NeoForge.EVENT_BUS.addListener((ItemTooltipEvent event) -> {
                if (!event.getItemStack().has(QUENCHED)) return;
                event.getToolTip().add(Math.min(1, event.getToolTip().size()), Component.translatable("tooltip.bloodforge.quenched").withStyle(ChatFormatting.DARK_RED));
            });
        }

        static void mark(ItemStack part) {
            // Armour plating has no stats a quench would change.
            if (part.getItem() instanceof ToolPartItem && BuiltInRegistries.ITEM.getKey(part.getItem()).getNamespace().equals("hephaestus_tools")) part.set(QUENCHED, true);
        }

        public static int level(ItemStack tool) {
            return ToolStack.getConstruction(tool).modifiers().stream().filter(entry -> entry.id().equals(MODIFIER)).mapToInt(ModifierEntry::level).findFirst().orElse(0);
        }

        public static ItemStack build(ItemStack tool, int quenched) {
            if (quenched <= 0 || tool.isEmpty() || !Feature.BLOOD_QUENCHING.on()) return tool;
            return ToolStack.withUpdatedConstruction(tool, old -> {
                List<ModifierEntry> modifiers = new ArrayList<>(old.modifiers());
                modifiers.add(new ModifierEntry(MODIFIER, quenched));
                return new ToolConstructionData(old.materials(), modifiers, old.damage(), old.broken());
            });
        }
    }
}
