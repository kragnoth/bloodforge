package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.cultivar.api.plant.Plant;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.transfer.ResourceHandler;
import net.neoforged.neoforge.transfer.item.ItemResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Predicate;

/** What's in the Seed Vaults and tagged containers golems take from and bring back to. */
final class Supplies {
    static final TagKey<Block> CONTAINERS = TagKey.create(Registries.BLOCK, Bloodforge.id("golem_supplies"));
    /** Seeds and Seed Vaults are looked up only with Cog & Cultivar around. */
    private static final boolean SEEDS = ModList.get().isLoaded("cultivar");

    record Find(BlockPos pos, ItemStack stack, long count, @Nullable ResourceKey<Plant> species, double score) {}

    private final ServerLevel level;
    private final List<BlockPos> stores;
    private final List<Find> contents = new ArrayList<>();
    private final Map<ResourceKey<Plant>, Long> seeds = new HashMap<>();
    private final Map<BlockPos, Shelf> vaults = new HashMap<>();

    private record Shelf(int version, List<Find> finds) {}

    Supplies(ServerLevel level, List<BlockPos> cells, @Nullable Supplies before) {
        this.level = level;
        this.stores = new ArrayList<>();
        for (BlockPos pos : cells) {
            if (isStore(level, pos) && !stores.contains(otherHalf(level.getBlockState(pos), pos))) stores.add(pos);
        }
        if (before != null) vaults.putAll(before.vaults);
        vaults.keySet().retainAll(stores);
    }

    /** Both halves of a double chest open the same inventory. */
    private static @Nullable BlockPos otherHalf(BlockState state, BlockPos pos) {
        return state.getBlock() instanceof ChestBlock && state.getValue(ChestBlock.TYPE) != ChestType.SINGLE
                ? pos.relative(ChestBlock.getConnectedDirection(state)) : null;
    }

    static boolean isStore(ServerLevel level, BlockPos pos) {
        return vault(level, pos) != null || level.getBlockState(pos).is(CONTAINERS);
    }

    private static @Nullable ResourceHandler<ItemResource> at(ServerLevel level, BlockPos pos) {
        var vault = vault(level, pos);
        return vault != null ? vault : level.getCapability(Capabilities.Item.BLOCK, pos, null);
    }

    private static @Nullable ResourceHandler<ItemResource> vault(ServerLevel level, BlockPos pos) {
        return SEEDS ? Plants.vault(level, pos) : null;
    }

    /** Best seeds first. */
    void refresh() {
        contents.clear();
        seeds.clear();
        for (BlockPos pos : stores) {
            if (vault(level, pos) != null) {
                int version = Plants.vaultVersion(level, pos);
                contents.addAll(vaults.compute(pos, (key, shelf) ->
                        shelf != null && shelf.version == version ? shelf : new Shelf(version, read(pos))).finds);
            } else {
                contents.addAll(read(pos));
            }
        }
        contents.sort(Comparator.comparingDouble(Find::score).reversed());
        for (Find find : contents) {
            if (find.species != null) seeds.merge(find.species, find.count, Long::sum);
        }
    }

    private List<Find> read(BlockPos pos) {
        List<Find> finds = new ArrayList<>();
        var items = at(level, pos);
        for (int slot = 0; items != null && slot < items.size(); slot++) {
            ItemResource held = items.getResource(slot);
            if (held.isEmpty()) continue;
            ItemStack stack = held.toStack(1);
            var species = SEEDS ? Plants.species(stack, level) : null;
            finds.add(new Find(pos, stack, items.getAmountAsLong(slot), species, species == null ? 0 : Plants.score(stack, level)));
        }
        return finds;
    }

    ServerLevel level() {
        return level;
    }

    List<BlockPos> stores() {
        return stores;
    }

    boolean hasRoom(ItemStack stack) {
        return stores.stream().anyMatch(pos -> hasRoom(level, pos, stack));
    }

    @Nullable Find best(Predicate<Find> wanted) {
        return contents.stream().filter(wanted).findFirst().orElse(null);
    }

    @Nullable Find worst(Predicate<Find> wanted) {
        return contents.stream().filter(wanted).reduce((better, worse) -> worse).orElse(null);
    }

    @Nullable Find any(Predicate<ItemStack> wanted) {
        return contents.stream().filter(find -> wanted.test(find.stack)).findFirst().orElse(null);
    }

    long count(ResourceKey<Plant> species) {
        return seeds.getOrDefault(species, 0L);
    }

    long count(Predicate<ItemStack> wanted) {
        return contents.stream().filter(find -> wanted.test(find.stack)).mapToLong(Find::count).sum();
    }

    static ItemStack take(ServerLevel level, BlockPos pos, ItemStack kind, int amount) {
        var items = at(level, pos);
        if (items == null || amount <= 0) return ItemStack.EMPTY;
        try (Transaction tx = Transaction.openRoot()) {
            int taken = items.extract(ItemResource.of(kind), amount, tx);
            tx.commit();
            return taken == 0 ? ItemStack.EMPTY : kind.copyWithCount(taken);
        }
    }

    /** What didn't fit. */
    static ItemStack put(ServerLevel level, BlockPos pos, ItemStack stack) {
        var items = at(level, pos);
        if (items == null || stack.isEmpty()) return stack;
        try (Transaction tx = Transaction.openRoot()) {
            int stored = items.insert(ItemResource.of(stack), stack.getCount(), tx);
            tx.commit();
            return stack.copyWithCount(stack.getCount() - stored);
        }
    }

    static boolean hasRoom(ServerLevel level, BlockPos pos, ItemStack stack) {
        var items = at(level, pos);
        if (items == null) return false;
        try (Transaction tx = Transaction.openRoot()) {
            return items.insert(ItemResource.of(stack), stack.getCount(), tx) > 0;
        }
    }
}
