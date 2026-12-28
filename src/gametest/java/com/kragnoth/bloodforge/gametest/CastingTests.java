package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.casting.Quenching;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.logistics.depot.DepotBehaviour;
import com.simibubi.create.content.logistics.depot.DepotBlockEntity;
import com.simibubi.create.foundation.blockEntity.behaviour.BlockEntityBehaviour;
import com.titammods.common.blockentities.TableBlockEntity;
import com.titammods.hephaestus_tools.materials.MaterialId;
import com.titammods.hephaestus_tools.table.ToolAssembly;
import com.titammods.hephaestus_tools.tools.nbt.ToolStack;
import com.titammods.hephaestus_tools.tools.part.ToolPartItem;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.util.FakePlayer;
import net.neoforged.neoforge.transfer.fluid.FluidResource;
import net.neoforged.neoforge.transfer.transaction.Transaction;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class CastingTests {
    private static final BlockPos LOW = new BlockPos(3, 1, 3);
    private static final BlockPos SPOUT = LOW.above(2);

    private CastingTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("casting_mould_on_depot", CastingTests::depot);
        tests.put("casting_fills_table", CastingTests::table);
        tests.put("casting_quenches", CastingTests::quench);
        tests.put("casting_slate_recipes", CastingTests::slates);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static ItemStack item(String id) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse(id)));
    }

    private static void pour(GameTestHelper h, BlockPos at, String fluid, int amount) {
        var tank = h.getLevel().getCapability(Capabilities.Fluid.BLOCK, h.absolutePos(at), Direction.UP);
        try (Transaction tx = Transaction.openRoot()) {
            int filled = tank.insert(FluidResource.of(BuiltInRegistries.FLUID.getValue(Identifier.parse(fluid))), amount, tx);
            tx.commit();
            check(h, filled == amount, "took " + filled + " of " + fluid);
        }
    }

    private static int left(GameTestHelper h) {
        return h.getLevel().getCapability(Capabilities.Fluid.BLOCK, h.absolutePos(SPOUT), Direction.UP).getAmountAsInt(0);
    }

    private static void block(GameTestHelper h, BlockPos at, String id) {
        h.setBlock(at, BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)));
    }

    /** One cast, then a wait until it's taken; the mould stays. */
    private static void depot(GameTestHelper h) {
        block(h, LOW, "create:depot");
        block(h, SPOUT, "create:spout");
        pour(h, SPOUT, "hephaestus:molten_iron", 200);
        var depot = h.getBlockEntity(LOW, DepotBlockEntity.class);
        depot.setHeldItem(item("hephaestus:ingot_cast"));
        var output = BlockEntityBehaviour.get(depot, DepotBehaviour.TYPE).getProcessingOutputBuffer();
        h.runAfterDelay(100, () -> {
            check(h, output.getStackInSlot(0).is(Items.IRON_INGOT) && output.getStackInSlot(0).getCount() == 1, "cast " + output.getStackInSlot(0));
            check(h, depot.getHeldItem().is(item("hephaestus:ingot_cast").getItem()), "mould gone");
            check(h, left(h) == 110, "left " + left(h));
            output.setStackInSlot(0, ItemStack.EMPTY);
        });
        h.runAfterDelay(101, () -> h.succeedWhen(() -> check(h, left(h) == 20 && output.getStackInSlot(0).is(Items.IRON_INGOT), "no second cast")));
    }

    private static TableBlockEntity mouldTable(GameTestHelper h) {
        block(h, LOW, "hephaestus:seared_table");
        var table = h.getBlockEntity(LOW, TableBlockEntity.class);
        table.inventory.setStackInSlot(0, item("hephaestus_tools:pick_head_cast"));
        block(h, SPOUT, "create:spout");
        return table;
    }

    private static void table(GameTestHelper h) {
        var table = mouldTable(h);
        pour(h, SPOUT, "hephaestus:molten_iron", 500);
        h.succeedWhen(() -> {
            check(h, !table.inventory.getStackInSlot(1).isEmpty(), "nothing cast");
            check(h, left(h) == 320, "left " + left(h));
            check(h, !table.inventory.getStackInSlot(1).has(Quenching.QUENCHED), "quenched without blood");
        });
    }

    private static void quench(GameTestHelper h) {
        var table = mouldTable(h);
        pour(h, LOW, "hephaestus:molten_iron", 180);
        pour(h, SPOUT, "neovitae:essentia_vitae_source", 250);
        h.runAfterDelay(60, () -> {
            ItemStack part = table.inventory.getStackInSlot(1);
            check(h, part.has(Quenching.QUENCHED), "not quenched in time: " + part);
            check(h, left(h) == 150, "blood left " + left(h));
            assembles(h, part);
            MaterialId iron = MaterialId.of("hephaestus_tools", "iron");
            ItemStack plain = ToolStack.createTool(item("hephaestus_tools:pickaxe"), List.of(iron, iron, iron));
            ItemStack hard = Quenching.Tools.build(plain.copy(), 2);
            check(h, Quenching.Tools.level(hard) == 2, "tool forgot its quenching");
            check(h, ToolStack.getProperties(hard).getAttackDamage() > ToolStack.getProperties(plain).getAttackDamage(), "no harder");
            check(h, ToolStack.getProperties(hard).getDurability() == ToolStack.getProperties(plain).getDurability(), "durability changed");
            h.succeed();
        });
    }

    /** A quenched head and plain parts in the inventory, built the way the workbench does it. */
    private static void assembles(GameTestHelper h, ItemStack head) {
        MaterialId iron = MaterialId.of("hephaestus_tools", "iron");
        ToolAssembly.init();
        ToolAssembly pickaxe = ToolAssembly.REGISTRY.stream().filter(a -> a.result() == item("hephaestus_tools:pickaxe").getItem()).findFirst().orElseThrow();
        var player = new FakePlayer(h.getLevel(), new GameProfile(UUID.randomUUID(), "smith"));
        player.getInventory().add(head.copy());
        for (int i = 1; i < pickaxe.parts().size(); i++) player.getInventory().add(((ToolPartItem) pickaxe.parts().get(i)).withMaterial(iron));
        check(h, pickaxe.craftVariant(player, iron), "couldn't build");
        int level = 0;
        for (int i = 0; i < player.getInventory().getContainerSize(); i++) level = Math.max(level, Quenching.Tools.level(player.getInventory().getItem(i)));
        check(h, level == 1, "built with " + level + " quenched parts");
        try {
            Class.forName("com.titammods.hephaestus_tools.tables.menu.ArsenalTableMenu");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException(e);
        }
    }

    private static void slates(GameTestHelper h) {
        long found = h.getLevel().getServer().getRecipeManager().getRecipes().stream().filter(r -> r.id().identifier().toString().startsWith("bloodforge:slates/")).count();
        check(h, found == 6, "recipes loaded: " + found);
        h.succeed();
    }
}
