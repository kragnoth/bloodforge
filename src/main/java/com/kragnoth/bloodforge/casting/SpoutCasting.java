package com.kragnoth.bloodforge.casting;

import com.kragnoth.bloodforge.Deeds;
import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.api.behaviour.spouting.BlockSpoutingBehaviour;
import com.simibubi.create.content.fluids.spout.SpoutBlockEntity;
import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.titammods.common.recipe.HephaestusRecipeCache;
import com.titammods.setup.ModBlockEntities;
import com.titammods.setup.ModRecipes.CastingTableRecipe;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.fluids.FluidStack;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.List;

/** A spout casts into a mould lying on the depot below, over and over, or fills a casting table or basin. */
public final class SpoutCasting {
    private SpoutCasting() {}

    public static void register(IEventBus modBus) {
        modBus.addListener((FMLCommonSetupEvent event) -> event.enqueueWork(() -> {
            BlockSpoutingBehaviour.BY_BLOCK_ENTITY.register(ModBlockEntities.TABLE.get(), SpoutCasting::fill);
            BlockSpoutingBehaviour.BY_BLOCK_ENTITY.register(ModBlockEntities.BASIN.get(), SpoutCasting::fill);
        }));
    }

    private static int fill(Level level, BlockPos pos, SpoutBlockEntity spout, FluidStack fluid, boolean simulate) {
        if (fluid.isEmpty()) return 0;
        if (Feature.BLOOD_QUENCHING.on()) {
            int blood = Quenching.quench(level, pos, fluid, simulate);
            if (blood > 0) return blood;
        }
        if (!Feature.SPOUT_CASTING.on()) return 0;
        var mould = level.getCapability(Capabilities.Fluid.BLOCK, pos, Direction.UP);
        if (mould == null) return 0;
        try (Transaction tx = Transaction.openRoot()) {
            int filled = mould.insert(FluidResource.of(fluid), fluid.getAmount(), tx);
            if (!simulate) {
                tx.commit();
                if (filled > 0) Deeds.near(level, pos, "spout_cast");
            }
            return filled;
        }
    }

    public interface Spout {
        FluidStack bloodforge$fluid();

        void bloodforge$setFluid(FluidStack fluid);
    }

    /** Only moulds that aren't used up; metal casts away the rest at a casting table. */
    private static @Nullable CastingTableRecipe recipe(Level level, ItemStack mould, FluidStack fluid) {
        CastingTableRecipe recipe = HephaestusRecipeCache.table(level, mould, fluid.getFluid());
        return recipe != null && recipe.cast().isPresent() && !recipe.castConsumed() ? recipe : null;
    }

    /** Null leaves the item to the spout's own recipes. */
    public static @Nullable ProcessingResult work(SpoutBlockEntity spout, TransportedItemStack item, TransportedItemStackHandlerBehaviour handler) {
        Level level = spout.getLevel();
        if (!Feature.SPOUT_CASTING.on() || level == null || level.isClientSide()) return null;
        DepotBehaviour depot = BlockEntityBehaviour.get(handler.blockEntity, DepotBehaviour.TYPE);
        if (depot == null) return null;
        FluidStack fluid = ((Spout) spout).bloodforge$fluid();
        CastingTableRecipe recipe = fluid.isEmpty() ? null : recipe(level, item.stack, fluid);
        if (recipe == null) return null;
        // The mould never runs out, so the last cast has to be taken away first.
        if (!depot.isOutputEmpty() || recipe.fluidAmount() > fluid.getAmount()) return ProcessingResult.HOLD;
        if (spout.processingTicks == -1) {
            spout.processingTicks = SpoutBlockEntity.FILLING_TIME;
            spout.notifyUpdate();
            level.playSound(null, spout.getBlockPos(), SoundEvents.BUCKET_EMPTY_LAVA, SoundSource.BLOCKS, 0.5f, 1.2f);
        }
        if (spout.processingTicks != 5) return ProcessingResult.HOLD;
        TransportedItemStack cast = item.copy();
        cast.stack = recipe.result().copy();
        cast.clearFanProcessingData();
        handler.handleProcessingOnItem(item, TransportedResult.convertToAndLeaveHeld(List.of(cast), item.copy()));
        fluid.shrink(recipe.fluidAmount());
        ((Spout) spout).bloodforge$setFluid(fluid);
        spout.sendSplash = true;
        spout.notifyUpdate();
        Deeds.near(level, spout.getBlockPos(), "spout_cast");
        level.playSound(null, handler.getPos(), SoundEvents.LAVA_EXTINGUISH, SoundSource.BLOCKS, 0.4f, 1.6f);
        return ProcessingResult.HOLD;
    }
}
