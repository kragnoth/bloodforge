package com.kragnoth.bloodforge.lantern;

import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.EnumProperty;

/** The lantern's look when Amendments holds it. It has no item, and can't be placed. */
public class HeldLantern extends Block {
    private static final EnumProperty<Flame> FLAME = EnumProperty.create("flame", Flame.class);

    public HeldLantern(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FLAME, Flame.NONE));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FLAME);
    }

    public static BlockState of(ItemStack lantern) {
        return LastLantern.HELD.get().defaultBlockState().setValue(FLAME, lantern.getOrDefault(LastLantern.FLAME, Flame.NONE));
    }
}
