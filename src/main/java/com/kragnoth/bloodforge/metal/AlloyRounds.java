package com.kragnoth.bloodforge.metal;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.creativearsenal.content.arsenal.BulletEntity;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.component.TooltipDisplay;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import org.jspecify.annotations.Nullable;

import java.util.List;
import java.util.function.Consumer;

/** Creative Arsenal's cartridges with an alloy tip. A bullet carries its alloy from the gun to whatever it hits. */
public final class AlloyRounds {
    public static final List<String> CALIBERS = List.of("pistol_round", "magnum_round", "rifle_round", "heavy_round");
    private static final String TIP = "bloodforge_tip";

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

    public static void register(IEventBus modBus) {
        DeferredRegister.Items items = DeferredRegister.createItems(Bloodforge.MOD_ID);
        List<DeferredItem<Round>> rounds = Alloys.ALL.keySet().stream().filter(alloy -> alloy != Alloy.PRIMORDIAL)
                .flatMap(alloy -> CALIBERS.stream().map(caliber -> items.registerItem(alloy.id() + "_" + caliber, props -> new Round(alloy, props)))).toList();
        items.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().identifier().equals(Bloodforge.id("bloodforge")) && Feature.ALLOY_ROUNDS.on() && Feature.ALLOYS.on()) rounds.forEach(round -> event.accept(round.get()));
        });
    }

    public static void load(Entity bullet, @Nullable Item round) {
        if (round instanceof Round tipped && Feature.ALLOY_ROUNDS.on()) bullet.getPersistentData().putString(TIP, tipped.alloy.id());
    }

    /** A gun remembers one ammo type for all it holds, so a loaded one takes no other tip until it is empty. */
    public static @Nullable Item choose(@Nullable Item chosen, @Nullable Item loaded, boolean empty) {
        return empty || chosen == loaded || !(chosen instanceof Round) && !(loaded instanceof Round) ? chosen : null;
    }

    static boolean tipped(DamageSource source, Alloy alloy) {
        return source.getDirectEntity() instanceof BulletEntity bullet && alloy.id().equals(bullet.getPersistentData().getStringOr(TIP, ""));
    }
}
