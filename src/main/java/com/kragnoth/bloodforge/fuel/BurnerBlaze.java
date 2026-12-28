package com.kragnoth.bloodforge.fuel;

import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.AllBlockEntityTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.fluids.capability.templates.FluidTank;

/** Lets Blaze Burners take molten blaze. */
public final class BurnerBlaze {
    /** Heats as long as one Blaze Cake. */
    private static final int DOSE = 500;
    private static final String KEPT = "bloodforge_molten_blaze";

    private BurnerBlaze() {}

    public interface Burner {
        Tank bloodforge$tank();

        boolean bloodforge$burn(ItemStack fuel);
    }

    public static void register(IEventBus modBus) {
        modBus.addListener(EventPriority.LOWEST, (RegisterCapabilitiesEvent event) ->
            event.registerBlockEntity(Capabilities.FluidHandler.BLOCK, AllBlockEntityTypes.HEATER.get(), (burner, side) -> Feature.BURNER_BLAZE.on() ? ((Burner) burner).bloodforge$tank() : null));
    }

    public static final class Tank extends FluidTank {
        private final BlockEntity burner;

        public Tank(BlockEntity burner) {
            super(2 * DOSE, fluid -> BuiltInRegistries.FLUID.getKey(fluid.getFluid()).equals(blaze()));
            this.burner = burner;
        }

        private static ResourceLocation blaze() {
            return ResourceLocation.fromNamespaceAndPath("hephaestus", "molten_blaze");
        }

        @Override
        protected void onContentsChanged() {
            burner.setChanged();
        }

        public void write(CompoundTag tag) {
            if (getFluidAmount() > 0) tag.putInt(KEPT, getFluidAmount());
        }

        public void read(CompoundTag tag) {
            int kept = tag.getInt(KEPT);
            fluid = kept > 0 ? new FluidStack(BuiltInRegistries.FLUID.get(blaze()), kept) : FluidStack.EMPTY;
        }

        public void burn() {
            if (getFluidAmount() < DOSE || !Feature.BURNER_BLAZE.on()) return;
            var cake = new ItemStack(BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("create", "blaze_cake")));
            if (((Burner) burner).bloodforge$burn(cake)) drain(DOSE, FluidAction.EXECUTE);
        }
    }
}
