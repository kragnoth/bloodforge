package com.kragnoth.bloodforge.golem;

import com.breakinblocks.neovitae.api.recipe.AraVitaeInput;
import com.breakinblocks.neovitae.api.recipe.AraVitaeRecipe;
import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.datacomponent.Binding;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.recipe.NVRecipes;
import com.kragnoth.bloodforge.config.Feature;
import com.leclowndu93150.thaumaturge.api.golems.seals.ISealEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.level.block.Block;
import org.jspecify.annotations.Nullable;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Brings blood altars what the results in the seal's filter are made from, and stores what comes out. */
final class AcolyteBehavior extends ErrandBehavior {
    /** Longer than it takes to plan again. An altar would otherwise turn a finished slate into the next one within two seconds. */
    private static final int HOLD_TICKS = 60;

    private record Order(Item result, int limit) {}

    private record Offering(Supplies.Find find, Item result) {}

    private final List<BlockPos> altars = new ArrayList<>();
    /** What the ingredient on its way to each altar will become. */
    private final Map<BlockPos, Item> promised = new HashMap<>();

    AcolyteBehavior() {
        super(Feature.ACOLYTE_SEAL);
    }

    @Override
    protected void survey(ServerLevel level, ISealEntity seal, List<BlockPos> cells) {
        altars.clear();
        for (BlockPos pos : cells) {
            if (level.getBlockEntity(pos) instanceof AraVitaeTile) altars.add(pos);
        }
        promised.keySet().retainAll(altars);
    }

    @Override
    protected void plan(ServerLevel level, ISealEntity seal) {
        List<Order> orders = orders(seal);
        if (orders.isEmpty()) return;
        promised.keySet().removeIf(pos -> !isUnderWay(purpose(pos)));
        for (BlockPos pos : altars) {
            if (!(level.getBlockEntity(pos) instanceof AraVitaeTile altar) || !claim(level, pos)) continue;
            if (isFinished(altar, orders)) {
                if (altar.getCooldownAfterCrafting() > 0) altar.setCooldownAfterCrafting(HOLD_TICKS);
                if (supplies.hasRoom(altar.inv.getStackInSlot(0))) collect(seal, pos);
            } else if (isIdle(altar)) {
                supply(level, seal, pos, altar, orders);
            }
        }
    }

    private static String purpose(BlockPos altar) {
        return "altar/" + altar.asLong();
    }

    private void supply(ServerLevel level, ISealEntity seal, BlockPos pos, AraVitaeTile altar, List<Order> orders) {
        fetch(seal, purpose(pos), () -> {
            Offering offering = offering(level, altar, orders);
            if (offering == null) return null;
            promised.put(pos, offering.result);
            return offering.find;
        }, 1, 0);
        deliver(seal, purpose(pos), pos, (at, stack) -> {
            if (!(at.getBlockEntity(pos) instanceof AraVitaeTile now) || !isIdle(now)) return stack;
            AraVitaeRecipe recipe = recipe(at, now, stack);
            if (recipe == null || !isListed(orders(seal), recipe.getResult()) || !canFinish(now, recipe)) return stack;
            ItemStack rest = Supplies.put(at, pos, stack);
            now.checkAction();
            show(at, pos);
            return rest;
        });
    }

    private void collect(ISealEntity seal, BlockPos pos) {
        errand(seal, "collect/" + pos.asLong(), pos, ErrandBehavior::isFree, (level, golem) -> {
            if (!(level.getBlockEntity(pos) instanceof AraVitaeTile altar) || !isFinished(altar, orders(seal))) return;
            ItemStack stack = altar.inv.getStackInSlot(0);
            if (!supplies.hasRoom(stack)) return;
            stack = Supplies.take(level, pos, stack, Math.min(stack.getCount(), golem.hands().room(stack)));
            if (altar.getCooldownAfterCrafting() > 0) altar.setCooldownAfterCrafting(1);
            show(level, pos);
            bringBack(level, golem, stack);
        });
    }

    private static void show(ServerLevel level, BlockPos pos) {
        level.sendBlockUpdated(pos, level.getBlockState(pos), level.getBlockState(pos), Block.UPDATE_ALL);
    }

    /** The result there's least of comes first. */
    private @Nullable Offering offering(ServerLevel level, AraVitaeTile altar, List<Order> orders) {
        Map<Item, Long> stock = new HashMap<>();
        for (Order order : orders) stock.computeIfAbsent(order.result, item -> stocked(level, item));
        var recipes = level.getRecipeManager().getAllRecipesFor(NVRecipes.ARA_VITAE_TYPE.get());
        return orders.stream()
                .filter(order -> order.limit == 0 || stock.get(order.result) < order.limit)
                .sorted(Comparator.comparingLong(order -> stock.get(order.result)))
                .flatMap(order -> recipes.stream().map(RecipeHolder::value)
                        .filter(recipe -> recipe.getResult().is(order.result) && canFinish(altar, recipe))
                        .map(recipe -> supplies.any(stack -> recipe.getInput().test(stack) && !isBound(stack) && recipe(level, altar, stack) == recipe))
                        .filter(find -> find != null)
                        .map(find -> new Offering(find, order.result)))
                .findFirst().orElse(null);
    }

    /** In store, in hand, or being made. */
    private long stocked(ServerLevel level, Item item) {
        long count = supplies.count(stack -> stack.is(item)) + inHand(stack -> stack.is(item))
                + promised.values().stream().filter(item::equals).count();
        for (BlockPos pos : altars) {
            if (!(level.getBlockEntity(pos) instanceof AraVitaeTile altar)) continue;
            AraVitaeRecipe running = altar.isActive() ? altar.getCurrentRecipe() : null;
            if (running == null ? altar.inv.getStackInSlot(0).is(item) : running.getResult().is(item)) count++;
        }
        return count;
    }

    private static List<Order> orders(ISealEntity seal) {
        List<Order> orders = new ArrayList<>();
        seal.filter().ifPresent(filter -> {
            for (int slot = 0; slot < filter.stacks().size(); slot++) {
                if (!filter.stack(slot).isEmpty()) orders.add(new Order(filter.stack(slot).getItem(), filter.limit(slot)));
            }
        });
        return orders;
    }

    private static boolean isListed(List<Order> orders, ItemStack stack) {
        return orders.stream().anyMatch(order -> stack.is(order.result));
    }

    private static @Nullable AraVitaeRecipe recipe(ServerLevel level, AraVitaeTile altar, ItemStack stack) {
        return level.getRecipeManager().getRecipeFor(NVRecipes.ARA_VITAE_TYPE.get(), new AraVitaeInput(stack, altar.getTier()), level)
                .map(RecipeHolder::value).orElse(null);
    }

    /** An empty output tank fills from the same blood while the altar works. */
    private static boolean canFinish(AraVitaeTile altar, AraVitaeRecipe recipe) {
        long blood = (long) altar.getMainTank() + altar.getReserveTank() + altar.getChargingTank()
                - Math.max(0, altar.getIOCapacity() - altar.getOutputTank());
        return recipe.getMinTier() <= altar.getTier() && recipe.getTotalBlood() <= blood;
    }

    private static boolean isIdle(AraVitaeTile altar) {
        return altar.inv.getStackInSlot(0).isEmpty() && !altar.isActive() && altar.getCooldownAfterCrafting() <= 0;
    }

    private static boolean isFinished(AraVitaeTile altar, List<Order> orders) {
        ItemStack stack = altar.inv.getStackInSlot(0);
        return !stack.isEmpty() && !altar.isActive() && !isBound(stack) && isListed(orders, stack);
    }

    /** Bound orbs and tools are someone's own. */
    private static boolean isBound(ItemStack stack) {
        return !stack.getOrDefault(NVDataComponents.BINDING, Binding.EMPTY).isEmpty();
    }
}
