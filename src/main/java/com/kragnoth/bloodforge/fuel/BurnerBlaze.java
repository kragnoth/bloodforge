package com.kragnoth.bloodforge.fuel;

import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.AllBlockEntityTypes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.capabilities.RegisterCapabilitiesEvent;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.fluid.FluidStacksResourceHandler;

/** Lets Blaze Burners take molten blaze. Newer Creates burn fluids themselves and only need the data map; older ones get a tank here. */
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
            event.registerBlockEntity(Capabilities.Fluid.BLOCK, AllBlockEntityTypes.HEATER.get(), (burner, side) -> Feature.BURNER_BLAZE.on() ? ((Burner) burner).bloodforge$tank() : null));
    }

    public static final class Tank extends FluidStacksResourceHandler {
        private final BlockEntity burner;

        public Tank(BlockEntity burner) {
            super(1, 2 * DOSE);
            this.burner = burner;
        }

        private static Identifier blaze() {
            return Identifier.fromNamespaceAndPath("hephaestus", "molten_blaze");
        }

        @Override
        public boolean isValid(int index, FluidResource fluid) {
            return BuiltInRegistries.FLUID.getKey(fluid.getFluid()).equals(blaze());
        }

        @Override
        protected void onContentsChanged(int index, FluidStack before) {
            burner.setChanged();
        }

        public void write(ValueOutput tag) {
            if (getAmountAsInt(0) > 0) tag.putInt(KEPT, getAmountAsInt(0));
        }

        public void read(ValueInput tag) {
            int kept = tag.getIntOr(KEPT, 0);
            stacks.set(0, kept > 0 ? new FluidStack(BuiltInRegistries.FLUID.getValue(blaze()), kept) : FluidStack.EMPTY);
        }

        public void burn() {
            int held = getAmountAsInt(0);
            if (held < DOSE || !Feature.BURNER_BLAZE.on()) return;
            var cake = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("create", "blaze_cake")));
            if (((Burner) burner).bloodforge$burn(cake)) set(0, getResource(0), held - DOSE);
        }
    }
}
