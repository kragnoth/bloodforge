package com.kragnoth.bloodforge.lantern;

import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.AirBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.IntegerProperty;

/** Light in the air around the bearer. Goes out by itself when they move on. */
public class LanternGlow extends AirBlock {
    static final IntegerProperty LEVEL = BlockStateProperties.LEVEL;
    static final int LASTS = 12;

    public LanternGlow(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(LEVEL, 15));
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(LEVEL);
    }

    @Override
    protected void onPlace(BlockState state, net.minecraft.world.level.Level level, BlockPos pos, BlockState old, boolean moved) {
        level.scheduleTick(pos, this, LASTS);
    }

    @Override
    protected void tick(BlockState state, ServerLevel level, BlockPos pos, RandomSource random) {
        if (LastLantern.isLighting(level, pos)) level.scheduleTick(pos, this, LASTS);
        else level.removeBlock(pos, false);
    }
}
