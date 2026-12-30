package com.kragnoth.bloodforge.tree;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BlockTags;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.block.LeavesBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.ItemAbilities;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.level.LevelEvent;
import net.neoforged.neoforge.event.level.BlockEvent;
import net.neoforged.neoforge.event.server.ServerStoppingEvent;
import net.neoforged.neoforge.event.tick.LevelTickEvent;
import net.minecraft.world.item.CreativeModeTab;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

/** Axes that take a tree down as Create's saw does, roots and all: it pops apart from the cut upwards. Sneaking cuts one block. */
public final class Saw {
    public static final ResourceLocation ID = Bloodforge.id("sawing");
    private static final ResourceKey<Enchantment> SAWING = ResourceKey.create(Registries.ENCHANTMENT, ID);
    /** How long the wood of a tree takes to come down, at two blocks a tick or more. */
    private static final int TICKS = 25;
    /** Leaves learn that their logs are gone one block a tick. Those that another tree still holds stay. */
    private static final int LEAVES_WAIT = 4, LEAVES_END = 60;

    private static final List<Falling> FALLING = new ArrayList<>();
    private static boolean asking;

    private Saw() {}

    private static final class Falling {
        final ServerLevel level;
        final ArrayDeque<Tree.Part> wood;
        final List<BlockPos> leaves;
        final boolean drops;
        final int pace;
        int waited;

        Falling(ServerLevel level, List<Tree.Part> wood, List<BlockPos> leaves, boolean drops) {
            this.level = level;
            this.wood = new ArrayDeque<>(wood);
            this.leaves = new ArrayList<>(leaves);
            this.drops = drops;
            this.pace = Math.max(2, (wood.size() + TICKS - 1) / TICKS);
        }

        void saw() {
            Tree.Part part = wood.poll();
            if (level.isLoaded(part.pos()) && level.getBlockState(part.pos()) == part.state()) level.destroyBlock(part.pos(), drops);
        }

        /** Whether it is all down. */
        boolean tick() {
            for (int i = 0; i < pace && !wood.isEmpty(); i++) saw();
            if (!wood.isEmpty() || ++waited < LEAVES_WAIT) return false;
            int most = Math.max(4, leaves.size() / 10);
            for (Iterator<BlockPos> left = leaves.iterator(); left.hasNext() && most > 0; ) {
                BlockPos pos = left.next();
                if (!level.isLoaded(pos)) {
                    left.remove();
                    continue;
                }
                BlockState state = level.getBlockState(pos);
                if (!Tree.grown(state)) left.remove();
                else if (state.getValue(LeavesBlock.DISTANCE) == LeavesBlock.DECAY_DISTANCE) {
                    level.destroyBlock(pos, drops);
                    left.remove();
                    most--;
                }
            }
            return leaves.isEmpty() || waited > LEAVES_END;
        }
    }

    public static void register(IEventBus modBus) {
        // last, so that whatever protects the block has spoken
        NeoForge.EVENT_BUS.addListener(EventPriority.LOWEST, Saw::cut);
        NeoForge.EVENT_BUS.addListener((LevelTickEvent.Post event) -> {
            if (!FALLING.isEmpty() && event.getLevel() instanceof ServerLevel level) FALLING.removeIf(tree -> tree.level == level && tree.tick());
        });
        // no half a tree is saved
        NeoForge.EVENT_BUS.addListener((ServerStoppingEvent event) -> {
            FALLING.forEach(tree -> {
                while (!tree.wood.isEmpty()) tree.saw();
            });
            FALLING.clear();
        });
        NeoForge.EVENT_BUS.addListener((LevelEvent.Unload event) -> FALLING.removeIf(tree -> tree.level == event.getLevel()));
        modBus.addListener(EventPriority.LOWEST, (BuildCreativeModeTabContentsEvent event) -> {
            if (!Feature.SAW_ENCHANTMENT.on()) {
                List.copyOf(event.getParentEntries()).stream().filter(Saw::book).forEach(stack -> event.remove(stack, CreativeModeTab.TabVisibility.PARENT_TAB_ONLY));
                List.copyOf(event.getSearchEntries()).stream().filter(Saw::book).forEach(stack -> event.remove(stack, CreativeModeTab.TabVisibility.SEARCH_TAB_ONLY));
            }
        });
    }

    private static boolean book(ItemStack stack) {
        var enchantments = stack.get(DataComponents.STORED_ENCHANTMENTS);
        return enchantments != null && enchantments.keySet().stream().anyMatch(enchantment -> enchantment.is(SAWING));
    }

    private static boolean saws(ServerLevel level, ItemStack stack) {
        if (Feature.SAW_AXES.on() && (stack.is(ItemTags.AXES) || stack.canPerformAction(ItemAbilities.AXE_STRIP))) return true;
        return Feature.SAW_ENCHANTMENT.on() && level.registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(SAWING)
                .filter(enchantment -> EnchantmentHelper.getItemEnchantmentLevel(enchantment, stack) > 0).isPresent();
    }

    private static void cut(BlockEvent.BreakEvent event) {
        if (asking || event.isCanceled() || !event.getState().is(BlockTags.LOGS) || !(event.getPlayer() instanceof ServerPlayer player)
                || player.isShiftKeyDown() || !(event.getLevel() instanceof ServerLevel level)) return;
        ItemStack stack = player.getMainHandItem();
        if (!saws(level, stack)) return;
        BlockPos pos = event.getPos().immutable();
        // what is coming down already isn't a new tree
        for (Falling tree : FALLING) if (tree.level == level && tree.wood.stream().anyMatch(part -> part.pos().equals(pos))) return;
        Tree tree = Tree.at(level, pos);
        if (tree == null) return;
        List<Tree.Part> wood = new ArrayList<>(tree.wood());
        asking = true;
        try {
            // each block could be in someone's claim
            wood.removeIf(part -> !part.pos().equals(pos) && CommonHooks.fireBlockBreak(level, player.gameMode.getGameModeForPlayer(), player, part.pos(), part.state()).isCanceled());
        } finally {
            asking = false;
        }
        // the saw takes the first block too: were it broken as usual, other tree mods would fell the same tree
        event.setCanceled(true);
        boolean drops = !player.isCreative();
        if (drops) {
            int wear = tree.logs();
            // a tree wears the axe as much as its logs would one by one, but never breaks it
            if (stack.isDamageableItem()) wear = Math.min(wear, stack.getMaxDamage() - stack.getDamageValue() - 1);
            if (wear > 0) stack.hurtAndBreak(wear, player, EquipmentSlot.MAINHAND);
            player.causeFoodExhaustion(0.005F * tree.logs());
        }
        FALLING.add(new Falling(level, wood, tree.leaves(), drops));
    }
}
