package com.kragnoth.bloodforge.gametest;

import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealPos;
import com.leclowndu93150.thaumaturge.content.golem.GolemProperties;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealEntity;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealHandler;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.registry.TTGolemParts;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.MobSpawnType;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.UUID;

/** A golem, its seal and a chest, for tests that may run without Cog & Cultivar. */
final class Golems {
    static final BlockPos CHEST = new BlockPos(2, 1, 2);

    private Golems() {}

    static SealEntity work(GameTestHelper h, ResourceLocation seal) {
        return work(h, seal, new BlockPos(5, 0, 5));
    }

    static SealEntity work(GameTestHelper h, ResourceLocation seal, BlockPos where) {
        var level = h.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("farmer".getBytes()), "farmer"));
        SealPos pos = new SealPos(h.absolutePos(where), Direction.UP);
        SealHandler.place(level, pos, seal, GolemHelper.sealType(seal).orElseThrow(), player);
        SealEntity placed = SealHandler.getSealEntity(level, pos);
        placed.setArea(new BlockPos(6, 4, 6));
        var golem = TTEntities.THAUMATURGE_GOLEM.get().create(level);
        BlockPos at = h.absolutePos(where.above());
        golem.moveTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        golem.setValidSpawn();
        golem.setOwner(player);
        golem.setProperties(GolemProperties.createDefault().withHead(TTGolemParts.HEAD_SMART.get()).withArms(TTGolemParts.ARMS_FINE.get()));
        golem.finalizeSpawn(level, level.getCurrentDifficultyAt(at), MobSpawnType.MOB_SUMMONED, null);
        level.addFreshEntity(golem);
        return placed;
    }

    static ChestBlockEntity chest(GameTestHelper h, ItemStack... stacks) {
        h.setBlock(CHEST, Blocks.CHEST);
        ChestBlockEntity chest = h.<ChestBlockEntity>getBlockEntity(CHEST);
        for (int i = 0; i < stacks.length; i++) chest.setItem(i, stacks[i]);
        return chest;
    }

    static int count(ChestBlockEntity chest, ItemStack kind) {
        int total = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (ItemStack.isSameItemSameComponents(chest.getItem(i), kind)) total += chest.getItem(i).getCount();
        }
        return total;
    }

    static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, message);
    }
}
