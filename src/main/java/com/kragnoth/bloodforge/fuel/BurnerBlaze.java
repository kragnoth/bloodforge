package com.kragnoth.bloodforge.fuel;

import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.AllBlockEntityTypes;
import com.simibubi.create.AllBlocks;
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
        modBus.addListener(EventPriority.LOWEST, (RegisterCapabilitiesEvent event) -> {
            if (event.isBlockRegistered(Capabilities.Fluid.BLOCK, AllBlocks.BLAZE_BURNER.get())) return;
            event.registerBlockEntity(Capabilities.Fluid.BLOCK, AllBlockEntityTypes.HEATER.get(), (burner, side) -> Feature.BURNER_BLAZE.on() ? ((Burner) burner).bloodforge$tank() : null);
        });
    }

    public static final class Tank extends FluidStacksResourceHandler {
        private final BlockEntity burner;

        public Tank(BlockEntity burner) {
            super(1, 2 * DOSE);
            this.burner = burner;
            int kept = burner.getPersistentData().getIntOr(KEPT, 0);
            if (kept > 0) stacks.set(0, new FluidStack(BuiltInRegistries.FLUID.getValue(blaze()), kept));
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
            burner.getPersistentData().putInt(KEPT, getAmountAsInt(0));
            burner.setChanged();
        }

        public void burn() {
            int held = getAmountAsInt(0);
            if (held < DOSE || !Feature.BURNER_BLAZE.on()) return;
            var cake = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("create", "blaze_cake")));
            if (((Burner) burner).bloodforge$burn(cake)) set(0, getResource(0), held - DOSE);
        }
    }
}
