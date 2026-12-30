package com.kragnoth.bloodforge.tree;

import com.kragnoth.bloodforge.Bloodforge;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.TagKey;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import org.jspecify.annotations.Nullable;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

/** What comes down when a tree is cut: the wood in the order it falls, and the leaves that may follow. */
record Tree(List<Part> wood, int logs, List<BlockPos> leaves) {
    record Part(BlockPos pos, BlockState state) {}

    private static final TagKey<Block> ROOTS = TagKey.create(Registries.BLOCK, Bloodforge.id("tree_roots"));
    /** What trees grow on. A log on it starts a trunk. */
    private static final TagKey<Block> GROUND = TagKey.create(Registries.BLOCK, Bloodforge.id("tree_ground"));
    /** More than this isn't one tree, but a forest or a building. */
    private static final int MOST = 3000;
    /** Fewer grown leaves than this around the wood, corners counted, and it is a log someone placed. Some mangroves touch only two. */
    private static final int LEAVES = 5;
    private static final int CAP = 5;

    /** Leaves nobody placed. */
    static boolean grown(BlockState state) {
        return state.getBlock() instanceof LeavesBlock && state.hasProperty(LeavesBlock.DISTANCE) && !state.getValue(LeavesBlock.PERSISTENT);
    }

    private static boolean cap(BlockState state) {
        return state.is(BlockTags.WART_BLOCKS) || state.is(Blocks.SHROOMLIGHT);
    }

    /** Oak for an oak log, stripped or not, and for oak wood. */
    private static String kind(Block block) {
        return BuiltInRegistries.BLOCK.getKey(block).toString().replace("stripped_", "").replaceFirst("_(log|wood|stem|hyphae)$", "");
    }

    /** Everything that can be walked to from the start, by the number of steps, nearest first. The start is in it. Null if there is no end to it. */
    private static @Nullable Map<BlockPos, Integer> walk(Collection<BlockPos> start, int steps, Predicate<BlockPos> through) {
        Map<BlockPos, Integer> found = new LinkedHashMap<>();
        ArrayDeque<BlockPos> next = new ArrayDeque<>();
        for (BlockPos pos : start) if (found.putIfAbsent(pos, 0) == null) next.add(pos);
        while (!next.isEmpty()) {
            BlockPos pos = next.poll();
            int step = found.get(pos) + 1;
            if (step > steps) continue;
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (found.containsKey(near) || !through.test(near)) continue;
                BlockPos at = near.immutable();
                found.put(at, step);
                next.add(at);
                if (found.size() > MOST) return null;
            }
        }
        return found;
    }

    /** Null if this is no tree. */
    static @Nullable Tree at(ServerLevel level, BlockPos cut) {
        Map<Block, String> kinds = new HashMap<>();
        String kind = kind(level.getBlockState(cut).getBlock());
        Map<BlockPos, Integer> logs = walk(List.of(cut), MOST, pos -> {
            if (!level.isLoaded(pos)) return false;
            BlockState state = level.getBlockState(pos);
            return state.is(BlockTags.LOGS) && kinds.computeIfAbsent(state.getBlock(), Tree::kind).equals(kind);
        });
        if (logs == null) return null;

        Set<BlockPos> mine = own(level, cut, logs);
        // it falls from the cut up
        Map<BlockPos, Integer> falling = walk(List.of(cut), MOST, pos -> pos.getY() >= cut.getY() && mine.contains(pos));
        List<Part> wood = new ArrayList<>();
        Set<BlockPos> leaves = new LinkedHashSet<>();
        Set<BlockPos> caps = new HashSet<>();
        Set<BlockPos> crown = new HashSet<>();
        for (BlockPos pos : falling.keySet()) {
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (crown.size() >= LEAVES) break;
                BlockState state = level.getBlockState(near);
                if (grown(state) || cap(state)) crown.add(near.immutable());
            }
            wood.add(new Part(pos, level.getBlockState(pos)));
            for (Direction side : Direction.values()) {
                BlockPos near = pos.relative(side);
                BlockState state = level.getBlockState(near);
                if (grown(state)) leaves.add(near);
                else if (cap(state)) caps.add(near);
            }
        }
        if (crown.size() < LEAVES) return null;
        int count = wood.size();

        if (!caps.isEmpty()) {
            Map<BlockPos, Integer> cap = walk(caps, CAP, pos -> level.isLoaded(pos) && cap(level.getBlockState(pos)));
            if (cap != null) cap.keySet().forEach(pos -> wood.add(new Part(pos, level.getBlockState(pos))));
        }
        // roots hold as long as any of the trunk does
        if (falling.size() == mine.size()) roots(level, falling.keySet()).forEach(pos -> wood.add(new Part(pos, level.getBlockState(pos))));
        return new Tree(wood, count, leaves(level, leaves));
    }

    /** The logs nearest to the trunk that is cut, where trees have grown into each other. */
    private static Set<BlockPos> own(ServerLevel level, BlockPos cut, Map<BlockPos, Integer> logs) {
        Set<BlockPos> bases = new LinkedHashSet<>();  // the one nearest to the cut comes first
        for (BlockPos pos : logs.keySet()) {
            BlockState below = level.getBlockState(pos.below());
            if (below.is(GROUND) || below.is(ROOTS)) bases.add(pos);
        }
        if (bases.isEmpty()) return logs.keySet();
        Set<BlockPos> trunk = walk(List.of(bases.iterator().next()), MOST, bases::contains).keySet();
        if (trunk.size() == bases.size()) return logs.keySet();
        Set<BlockPos> others = new HashSet<>(bases);
        others.removeAll(trunk);
        Map<BlockPos, Integer> here = walk(trunk, MOST, logs::containsKey), there = walk(others, MOST, logs::containsKey);
        Set<BlockPos> own = new HashSet<>();
        here.forEach((pos, steps) -> {
            if (steps <= there.getOrDefault(pos, MOST)) own.add(pos);
        });
        own.add(cut);
        return own;
    }

    /** The roots under these logs, but for those nearer to another trunk. */
    private static List<BlockPos> roots(ServerLevel level, Set<BlockPos> logs) {
        Predicate<BlockPos> root = pos -> level.isLoaded(pos) && level.getBlockState(pos).is(ROOTS);
        Map<BlockPos, Integer> here = walk(logs, MOST, root);
        if (here == null) return List.of();
        Set<BlockPos> others = new HashSet<>();
        for (BlockPos pos : here.keySet()) {
            if (logs.contains(pos)) continue;
            for (BlockPos near : BlockPos.betweenClosed(pos.offset(-1, -1, -1), pos.offset(1, 1, 1))) {
                if (!logs.contains(near) && level.isLoaded(near) && level.getBlockState(near).is(BlockTags.LOGS)) others.add(near.immutable());
            }
        }
        Map<BlockPos, Integer> there = others.isEmpty() ? Map.of() : walk(others, MOST, here::containsKey);
        List<BlockPos> roots = new ArrayList<>();
        here.forEach((pos, steps) -> {
            if (!logs.contains(pos) && (there == null || steps < there.getOrDefault(pos, MOST))) roots.add(pos);
        });
        return roots;
    }

    /** Leaves are counted outwards from their log, so whatever counts on from these may hang on this tree. */
    private static List<BlockPos> leaves(ServerLevel level, Set<BlockPos> first) {
        Set<BlockPos> found = new LinkedHashSet<>(first);
        ArrayDeque<BlockPos> next = new ArrayDeque<>(first);
        while (!next.isEmpty() && found.size() < MOST) {
            BlockPos pos = next.poll();
            int distance = level.getBlockState(pos).getValue(LeavesBlock.DISTANCE);
            for (Direction side : Direction.values()) {
                BlockPos near = pos.relative(side);
                if (found.contains(near) || !level.isLoaded(near)) continue;
                BlockState state = level.getBlockState(near);
                if (grown(state) && state.getValue(LeavesBlock.DISTANCE) > distance) {
                    found.add(near);
                    next.add(near);
                }
            }
        }
        return List.copyOf(found);
    }
}
