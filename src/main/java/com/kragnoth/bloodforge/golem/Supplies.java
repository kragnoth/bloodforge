package com.kragnoth.bloodforge.golem;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.cultivar.api.plant.Plant;
import com.kragnoth.cultivar.content.vault.SeedVaultBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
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

    record Find(BlockPos pos, ItemStack stack, long count, @Nullable ResourceKey<Plant> species, double score) {}

    private final ServerLevel level;
    private final List<BlockPos> stores;
    private final List<Find> contents = new ArrayList<>();
    private final Map<ResourceKey<Plant>, Long> seeds = new HashMap<>();

    Supplies(ServerLevel level, List<BlockPos> stores) {
        this.level = level;
        this.stores = stores;
    }

    static boolean isStore(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SeedVaultBlockEntity || level.getBlockState(pos).is(CONTAINERS);
    }

    private static @Nullable ResourceHandler<ItemResource> at(ServerLevel level, BlockPos pos) {
        return level.getBlockEntity(pos) instanceof SeedVaultBlockEntity vault ? vault.automation
                : level.getCapability(Capabilities.Item.BLOCK, pos, null);
    }

    void refresh() {
        contents.clear();
        seeds.clear();
        for (BlockPos pos : stores) {
            var items = at(level, pos);
            for (int slot = 0; items != null && slot < items.size(); slot++) {
                ItemResource held = items.getResource(slot);
                if (held.isEmpty()) continue;
                ItemStack stack = held.toStack(1);
                long count = items.getAmountAsLong(slot);
                var species = Plants.species(stack, level);
                contents.add(new Find(pos, stack, count, species, species == null ? 0 : Plants.score(stack, level)));
                if (species != null) seeds.merge(species, count, Long::sum);
            }
        }
    }

    ServerLevel level() {
        return level;
    }

    List<BlockPos> stores() {
        return stores;
    }

    boolean isEmpty() {
        return stores.isEmpty();
    }

    @Nullable Find best(Predicate<Find> wanted) {
        return contents.stream().filter(wanted).max(Comparator.comparingDouble(Find::score)).orElse(null);
    }

    @Nullable Find worst(Predicate<Find> wanted) {
        return contents.stream().filter(wanted).min(Comparator.comparingDouble(Find::score)).orElse(null);
    }

    @Nullable Find any(Predicate<ItemStack> wanted) {
        return contents.stream().filter(find -> wanted.test(find.stack)).findFirst().orElse(null);
    }

    long count(ResourceKey<Plant> species) {
        return seeds.getOrDefault(species, 0L);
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
