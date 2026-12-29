package com.kragnoth.bloodforge.line;

import com.simibubi.create.content.kinetics.belt.behaviour.BeltProcessingBehaviour.ProcessingResult;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour;
import com.simibubi.create.content.kinetics.belt.behaviour.TransportedItemStackHandlerBehaviour.TransportedResult;
import com.simibubi.create.content.kinetics.belt.transport.TransportedItemStack;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** A block that works items on the belt or depot next to it. */
abstract class Station {
    protected static final int WORK_TICKS = 40;
    /** How far from the station the blocks of {@link StepRecipe#nearby} may stand. */
    private static final int NEAR = 4;

    final StepKind kind;
    protected final Level level;
    /** The belt or depot. */
    protected final BlockPos line;
    protected final BlockEntity block;
    protected final BlockPos pos;
    protected int progress;
    private long looked = Long.MIN_VALUE;
    private @Nullable StepRecipe lookedFor;
    private boolean surrounded;

    Station(StepKind kind, Level level, BlockPos line, BlockEntity block) {
        this.kind = kind;
        this.level = level;
        this.line = line;
        this.block = block;
        this.pos = block.getBlockPos();
    }

    /** False when the recipe can never be done here, so the item moves on. */
    protected boolean canWork(ServerLevel level, StepRecipe recipe) {
        return true;
    }

    protected abstract boolean canPay(ServerLevel level, StepRecipe recipe);

    protected abstract void pay(ServerLevel level, StepRecipe recipe);

    /** Called every tick while an item is worked. */
    protected abstract void working(ServerLevel level);

    /** Are the blocks the recipe wants around the station there? Asked again once a second. */
    private boolean surrounded(ServerLevel level, StepRecipe recipe) {
        if (recipe.nearby().isEmpty()) return true;
        long now = level.getGameTime();
        if (recipe == lookedFor && now >= looked && now - looked < 20) return surrounded;
        Map<Block, Integer> count = new HashMap<>();
        for (BlockPos near : BlockPos.betweenClosed(pos.offset(-NEAR, -NEAR, -NEAR), pos.offset(NEAR, 2, NEAR))) {
            count.merge(level.getBlockState(near).getBlock(), 1, Integer::sum);
        }
        looked = now;
        lookedFor = recipe;
        surrounded = recipe.nearby().entrySet().stream().allMatch(want -> count.getOrDefault(BuiltInRegistries.BLOCK.getValue(want.getKey()), 0) >= want.getValue());
        return surrounded;
    }

    @Nullable StepRecipe recipe(ItemStack stack) {
        var assembly = SequencedAssemblyRecipe.getRecipe(level, stack, kind.getType(), StepRecipe.class);
        if (assembly.isPresent()) return assembly.get();
        SingleRecipeInput input = new SingleRecipeInput(stack);
        for (var holder : CreateRecipeAccess.<SingleRecipeInput, StepRecipe>byType(level, kind.getType())) {
            if (holder.value().matches(input, level)) return holder.value();
        }
        return null;
    }

    ProcessingResult work(StepRecipe recipe, TransportedItemStack item, TransportedItemStackHandlerBehaviour handler) {
        if (!(level instanceof ServerLevel server)) return ProcessingResult.HOLD;
        if (!canWork(server, recipe)) return ProcessingResult.PASS;
        if (!surrounded(server, recipe) || !canPay(server, recipe)) return ProcessingResult.HOLD;
        working(server);
        if (++progress < WORK_TICKS) return ProcessingResult.HOLD;
        progress = 0;
        pay(server, recipe);
        List<TransportedItemStack> done = new ArrayList<>();
        for (ItemStack stack : recipe.rollResults(server.getRandom())) {
            TransportedItemStack result = item.copy();
            result.stack = stack;
            result.clearFanProcessingData();
            done.add(result);
        }
        TransportedItemStack rest = item.copy();
        rest.stack.shrink(1);
        handler.handleProcessingOnItem(item, rest.stack.isEmpty() ? TransportedResult.convertTo(done) : TransportedResult.convertToAndLeaveHeld(done, rest));
        return ProcessingResult.HOLD;
    }
}
