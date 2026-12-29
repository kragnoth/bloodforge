package com.kragnoth.bloodforge.metal;

import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.Tool;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.common.NeoForge;
import pro.mikey.justhammers.HammerItem;

import java.util.ArrayList;
import java.util.List;

/**
 * One set of rules for the area a hammer digs, whether it is Just Hammers' or Hephaestus's. Each keeps its own size.
 * Blocks with contents stay, blocks far harder than the one hit stay, and while FTB Ultimine digs, the hammers don't widen its shape.
 */
public final class HammerDig {
    /** Up to this hardness a block goes along with any other, so no ore is left behind in soft stone. */
    private static final float ALWAYS = 5;
    /** Harder ones go along if they are at most this many times as hard as the block hit. Hephaestus's own limit. */
    private static final float RATIO = 3;
    private static final TagKey<Block> KEPT = TagKey.create(Registries.BLOCK, Identifier.fromNamespaceAndPath("justhammers", "hammer_no_smashy"));
    private static final ThreadLocal<Boolean> DIGGING = ThreadLocal.withInitial(() -> false);

    private HammerDig() {}

    public static void register() {
        if (ModList.get().isLoaded("ftbultimine")) UltimineDig.register(NeoForge.EVENT_BUS);
    }

    public static boolean on() {
        return Feature.HAMMER_DIGGING.on();
    }

    /** Whether FTB Ultimine picks this player's blocks right now. */
    public static boolean ultimining(Player player) {
        return on() && ModList.get().isLoaded("ftbultimine") && UltimineDig.busy(player);
    }

    /** Whether a hammer may take this block along with the one hit. */
    public static boolean takes(Level level, BlockPos pos) {
        BlockState state = level.getBlockState(pos);
        return !state.isAir() && !state.hasBlockEntity() && !state.is(KEPT) && level.getWorldBorder().isWithinBounds(pos);
    }

    /** The hardness to measure the others against. */
    public static float reference(float hit) {
        return hit <= 0 ? hit : Math.max(hit, ALWAYS / RATIO);
    }

    /** What a Just Hammers hammer takes along, the block hit left out. */
    public static List<BlockPos> area(Level level, Player player, ItemStack stack, HammerItem hammer, BlockPos center, Direction side) {
        List<BlockPos> area = new ArrayList<>();
        Tool tool = stack.get(DataComponents.TOOL);
        if (tool == null || player.isShiftKeyDown() || ultimining(player)) return area;
        BlockState hit = level.getBlockState(center);
        float reference = reference(hit.getDestroySpeed(level, center));
        if (reference <= 0 || !tool.isCorrectForDrops(hit)) return area;
        BlockPos.betweenClosedStream(HammerItem.getAreaOfEffect(center, side, hammer.getRadius(), hammer.getDepth())).forEach(pos -> {
            if (pos.equals(center) || !level.isInWorldBounds(pos) || !level.hasChunkAt(pos) || !takes(level, pos)) return;
            BlockState state = level.getBlockState(pos);
            float hardness = state.getDestroySpeed(level, pos);
            if (hardness > 0 && hardness <= reference * RATIO && tool.isCorrectForDrops(state)) area.add(pos.immutable());
        });
        return area;
    }

    /** Digs the area as if the player had mined each block, so claims, drops, experience and wear work as they do anywhere. */
    public static void swing(ServerPlayer player, ItemStack stack, HammerItem hammer, BlockPos center) {
        if (DIGGING.get() || !(player.pick(20, 0, false) instanceof BlockHitResult hit) || hit.getType() != HitResult.Type.BLOCK) return;
        Level level = player.level();
        List<BlockPos> area = area(level, player, stack, hammer, center, hit.getDirection());
        DIGGING.set(true);
        try {
            for (BlockPos pos : area) {
                // the block hit still has to be paid for, and one use has to stay
                if (player.getMainHandItem() != stack || !player.isCreative() && stack.getMaxDamage() - stack.getDamageValue() <= 2) break;
                if (takes(level, pos) && level.mayInteract(player, pos)) player.gameMode.destroyBlock(pos);
            }
        } finally {
            DIGGING.remove();
        }
    }
}
