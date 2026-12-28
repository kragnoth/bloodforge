package com.kragnoth.bloodforge.fuel;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.core.registries.Registries;
import net.minecraft.world.item.BucketItem;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LiquidBlock;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.Fluid;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.fluids.BaseFlowingFluid;
import net.neoforged.neoforge.fluids.FluidType;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.neoforged.neoforge.registries.NeoForgeRegistries;

/** What burns in blood, for Creative Engineering's engines. */
public final class Ichor {
    private static final DeferredRegister<FluidType> TYPES = DeferredRegister.create(NeoForgeRegistries.Keys.FLUID_TYPES, Bloodforge.MOD_ID);
    private static final DeferredRegister<Fluid> FLUIDS = DeferredRegister.create(Registries.FLUID, Bloodforge.MOD_ID);
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(Bloodforge.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(Bloodforge.MOD_ID);

    private static final DeferredHolder<FluidType, FluidType> TYPE = TYPES.register("ichor", () -> new FluidType(FluidType.Properties.create().density(1100).viscosity(1500).lightLevel(6)));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Source> SOURCE = FLUIDS.register("ichor", () -> new BaseFlowingFluid.Source(properties()));
    public static final DeferredHolder<Fluid, BaseFlowingFluid.Flowing> FLOWING = FLUIDS.register("flowing_ichor", () -> new BaseFlowingFluid.Flowing(properties()));
    private static final DeferredBlock<LiquidBlock> BLOCK = BLOCKS.registerBlock("ichor_block", props -> new LiquidBlock(SOURCE.get(), props),
            () -> BlockBehaviour.Properties.ofFullCopy(Blocks.WATER).lightLevel(state -> 6));
    public static final DeferredItem<BucketItem> BUCKET = ITEMS.registerItem("ichor_bucket", props -> new BucketItem(SOURCE.get(), props.craftRemainder(Items.BUCKET).stacksTo(1)));

    private Ichor() {}

    private static BaseFlowingFluid.Properties properties() {
        return new BaseFlowingFluid.Properties(TYPE, SOURCE, FLOWING).block(BLOCK).bucket(BUCKET);
    }

    public static void register(IEventBus modBus) {
        TYPES.register(modBus);
        FLUIDS.register(modBus);
        BLOCKS.register(modBus);
        ITEMS.register(modBus);
        modBus.addListener((BuildCreativeModeTabContentsEvent event) -> {
            if (event.getTabKey().identifier().equals(Bloodforge.id("bloodforge")) && Feature.ICHOR.on()) event.accept(BUCKET.get());
        });
    }
}
