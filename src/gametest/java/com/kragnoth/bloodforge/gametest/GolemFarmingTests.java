package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.cultivar.api.CultivarRegistries;
import com.kragnoth.cultivar.api.genetics.Genome;
import com.kragnoth.cultivar.api.plant.Plant;
import com.kragnoth.cultivar.content.assay.AssayModule;
import com.kragnoth.cultivar.content.assay.AssayingEngineBlockEntity;
import com.kragnoth.cultivar.content.bed.BedMode;
import com.kragnoth.cultivar.content.bed.PlanterBedBlockEntity;
import com.kragnoth.cultivar.content.bed.PlanterBedModule;
import com.kragnoth.cultivar.content.core.CoreModule;
import com.kragnoth.cultivar.content.crop.CropBlockEntity;
import com.kragnoth.cultivar.content.crop.CropModule;
import com.kragnoth.cultivar.content.crop.CultivarSeedItem;
import com.kragnoth.cultivar.content.crop.TrellisBlock;
import com.kragnoth.cultivar.content.field.FieldCropBlockEntity;
import com.kragnoth.cultivar.content.field.FieldPlanting;
import com.kragnoth.cultivar.content.ledger.LedgerItem;
import com.kragnoth.cultivar.content.trial.TrialBedBlockEntity;
import com.kragnoth.cultivar.content.trial.TrialModule;
import com.leclowndu93150.thaumaturge.api.golems.GolemHelper;
import com.leclowndu93150.thaumaturge.api.golems.seals.SealPos;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import com.leclowndu93150.thaumaturge.content.golem.CropUtils;
import com.leclowndu93150.thaumaturge.content.golem.GolemProperties;
import com.leclowndu93150.thaumaturge.content.golem.seals.SealHandler;
import com.leclowndu93150.thaumaturge.registry.TTEntities;
import com.leclowndu93150.thaumaturge.registry.TTGolemParts;
import com.mojang.authlib.GameProfile;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.ChestBlock;
import net.minecraft.world.level.block.state.properties.ChestType;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.neoforged.neoforge.common.util.FakePlayerFactory;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class GolemFarmingTests {
    private static final BlockPos CHEST = new BlockPos(2, 1, 2);

    private GolemFarmingTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("golem_harvests_in_place", GolemFarmingTests::harvestsInPlace);
        tests.put("golem_gardener", GolemFarmingTests::gardener);
        tests.put("golem_seals_share_a_double_chest", GolemFarmingTests::sharesDoubleChest);
        tests.put("golem_store_seal_leaves_errands", GolemFarmingTests::storeSeal);
        tests.put("golem_returns_load_on_redstone", GolemFarmingTests::redstone);
        tests.put("golem_leaves_what_has_no_room", GolemFarmingTests::leavesWithoutRoom);
        tests.put("golem_breeder_assays", GolemFarmingTests::assays);
        tests.put("golem_breeder_stocks_trials", GolemFarmingTests::stocksTrials);
        tests.put("golem_breeder_breeds", GolemFarmingTests::breeds);
        tests.put("golem_features_load", GolemFarmingTests::featuresLoad);
    }

    private static Genome genome(GameTestHelper h, String species) {
        return Genome.base(h.getLevel().registryAccess().lookupOrThrow(CultivarRegistries.PLANT).getOrThrow(plant(species)));
    }

    private static ResourceKey<Plant> plant(String species) {
        return ResourceKey.create(CultivarRegistries.PLANT, Identifier.withDefaultNamespace(species));
    }

    private static ItemStack seeds(GameTestHelper h, String species, boolean assayed, int count) {
        return CultivarSeedItem.of(genome(h, species), assayed).copyWithCount(count);
    }

    private static CropBlockEntity trellis(GameTestHelper h, BlockPos pos) {
        h.setBlock(pos.below(), Blocks.FARMLAND);
        h.setBlock(pos, CropModule.TIMBER_TRELLIS.get());
        return h.getBlockEntity(pos, CropBlockEntity.class);
    }

    private static void work(GameTestHelper h, Identifier seal) {
        work(h, seal, new BlockPos(5, 0, 5));
    }

    private static void work(GameTestHelper h, Identifier seal, BlockPos where) {
        var level = h.getLevel();
        var player = FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("farmer".getBytes()), "farmer"));
        SealPos pos = new SealPos(h.absolutePos(where), Direction.UP);
        SealHandler.place(level, pos, seal, GolemHelper.sealType(seal).orElseThrow(), player);
        SealHandler.lookup(level, pos).setArea(new BlockPos(6, 4, 6));
        var golem = TTEntities.THAUMATURGE_GOLEM.get().create(level, EntitySpawnReason.MOB_SUMMONED);
        BlockPos at = h.absolutePos(where.above());
        golem.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 0, 0);
        golem.setValidSpawn();
        golem.setOwner(player);
        golem.setProperties(GolemProperties.createDefault().withHead(TTGolemParts.HEAD_SMART.get()).withArms(TTGolemParts.ARMS_FINE.get()));
        golem.finalizeSpawn(level, level.getCurrentDifficultyAt(at), EntitySpawnReason.MOB_SUMMONED, null);
        level.addFreshEntity(golem);
    }

    private static ChestBlockEntity chest(GameTestHelper h, ItemStack... stacks) {
        h.setBlock(CHEST, Blocks.CHEST);
        ChestBlockEntity chest = h.getBlockEntity(CHEST, ChestBlockEntity.class);
        for (int i = 0; i < stacks.length; i++) chest.setItem(i, stacks[i]);
        return chest;
    }

    private static int count(ChestBlockEntity chest, ItemStack kind) {
        int total = 0;
        for (int i = 0; i < chest.getContainerSize(); i++) {
            if (ItemStack.isSameItemSameComponents(chest.getItem(i), kind)) total += chest.getItem(i).getCount();
        }
        return total;
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static void harvestsInPlace(GameTestHelper h) {
        Genome wheat = genome(h, "wheat");
        int ripe = wheat.species().value().matureStage();
        var crop = trellis(h, new BlockPos(3, 1, 7));
        crop.plant(wheat, ripe);
        BlockPos ground = new BlockPos(8, 0, 7);
        h.setBlock(ground, Blocks.FARMLAND);
        FieldPlanting.plant(h.getLevel(), h.absolutePos(ground), wheat, ripe, true, null);
        var field = h.getBlockEntity(ground.above(), FieldCropBlockEntity.class);
        check(h, crop.isMature() && field.isMature(), "crops should start ripe");
        work(h, Identifier.fromNamespaceAndPath("thaumaturge", "harvest"));
        h.succeedWhen(() -> {
            check(h, !crop.isMature() && !field.isMature(), "not harvested yet");
            check(h, wheat.equals(crop.genome()) && wheat.equals(field.genome()), "the plant was lost");
        });
    }

    private static void gardener(GameTestHelper h) {
        var chest = chest(h, seeds(h, "wheat", true, 2), new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("cultivar:seed_meal")), 16));
        var empty = trellis(h, new BlockPos(3, 1, 7));
        var weedy = trellis(h, new BlockPos(8, 1, 7));
        weedy.plant(genome(h, "wheat"));
        weedy.setWeed(h.getLevel().registryAccess().lookupOrThrow(CultivarRegistries.WEED).listElements().findFirst().orElseThrow(), 1);
        work(h, Bloodforge.id("gardener"));
        h.succeedWhen(() -> {
            check(h, !weedy.hasWeed(), "weed still there");
            check(h, empty.hasPlant(), "trellis still empty");
            check(h, count(chest, seeds(h, "wheat", true, 1)) == 1, "the last seed should stay");
            check(h, weedy.stage() > 0, "never fertilized");
        });
    }

    /** Two seals over one double chest with two seeds and two empty trellises: one seed is planted, one stays, nobody dithers. */
    private static void sharesDoubleChest(GameTestHelper h) {
        var chest = chest(h, seeds(h, "wheat", true, 2));
        h.setBlock(CHEST, Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.LEFT));
        h.setBlock(CHEST.east(), Blocks.CHEST.defaultBlockState().setValue(ChestBlock.TYPE, ChestType.RIGHT));
        chest.setItem(0, seeds(h, "wheat", true, 2));
        var one = trellis(h, new BlockPos(3, 1, 7));
        var two = trellis(h, new BlockPos(8, 1, 7));
        work(h, Bloodforge.id("gardener"));
        work(h, Bloodforge.id("breeder"), new BlockPos(6, 0, 5));
        h.runAfterDelay(500, () -> {
            check(h, one.hasPlant() != two.hasPlant(), "planted: " + one.hasPlant() + ", " + two.hasPlant());
            check(h, count(chest, seeds(h, "wheat", true, 1)) == 1, "the last seed should stay");
            h.succeed();
        });
    }

    /** The golem stands at the chest's Store seal with a seed in hand, and still goes to plant it. */
    private static void storeSeal(GameTestHelper h) {
        chest(h, seeds(h, "wheat", true, 2));
        var level = h.getLevel();
        Identifier store = Identifier.fromNamespaceAndPath("thaumaturge", "fill");
        var empty = trellis(h, new BlockPos(8, 1, 7));
        work(h, Bloodforge.id("gardener"));
        SealPos lid = new SealPos(h.absolutePos(CHEST), Direction.UP);
        SealHandler.place(level, lid, store, GolemHelper.sealType(store).orElseThrow(),
                FakePlayerFactory.get(level, new GameProfile(UUID.nameUUIDFromBytes("farmer".getBytes()), "farmer")));
        check(h, SealHandler.lookup(level, lid) != null, "no Store seal");
        h.succeedWhen(() -> check(h, empty.hasPlant(), "still empty"));
    }

    private static void redstone(GameTestHelper h) {
        var chest = chest(h, seeds(h, "wheat", true, 2));
        trellis(h, new BlockPos(9, 1, 9));
        work(h, Bloodforge.id("gardener"));
        SealPos pos = new SealPos(h.absolutePos(new BlockPos(5, 0, 5)), Direction.UP);
        SealHandler.lookup(h.getLevel(), pos).setRedstoneControlled(true);
        boolean[] stopped = {false};
        h.onEachTick(() -> {
            if (stopped[0] || count(chest, seeds(h, "wheat", true, 1)) != 1) return;
            h.setBlock(new BlockPos(6, 0, 5), Blocks.REDSTONE_BLOCK);
            stopped[0] = true;
        });
        h.succeedWhen(() -> check(h, stopped[0] && count(chest, seeds(h, "wheat", true, 1)) == 2, "seed not brought back"));
    }

    private static void leavesWithoutRoom(GameTestHelper h) {
        var chest = chest(h);
        for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
        BlockPos at = new BlockPos(8, 1, 7);
        h.setBlock(at, AssayModule.ENGINE.get());
        var engine = h.getBlockEntity(at, AssayingEngineBlockEntity.class);
        engine.inventory.setStackInSlot(AssayingEngineBlockEntity.SEED_OUT, seeds(h, "wheat", true, 3));
        work(h, Bloodforge.id("breeder"));
        h.runAfterDelay(200, () -> {
            check(h, engine.inventory.getStackInSlot(AssayingEngineBlockEntity.SEED_OUT).getCount() == 3, "taken with nowhere to put it");
            chest.setItem(0, ItemStack.EMPTY);
        });
        h.runAfterDelay(201, () -> h.succeedWhen(() -> check(h, count(chest, seeds(h, "wheat", true, 1)) == 3, "not stored yet")));
    }

    private static void assays(GameTestHelper h) {
        var chest = chest(h, seeds(h, "wheat", false, 6));
        BlockPos at = new BlockPos(8, 1, 7);
        h.setBlock(at, AssayModule.ENGINE.get());
        var engine = h.getBlockEntity(at, AssayingEngineBlockEntity.class);
        h.onEachTick(() -> engine.advance(3200));
        work(h, Bloodforge.id("breeder"));
        h.succeedWhen(() -> check(h, count(chest, seeds(h, "wheat", true, 1)) == 6, "seeds not back: chest has "
                + chest.getItem(0) + " " + chest.getItem(1) + ", engine has " + engine.inventory.getStackInSlot(0) + " and " + engine.inventory.getStackInSlot(2)
                + ", golem has " + h.getEntities(TTEntities.THAUMATURGE_GOLEM.get()).stream().map(golem -> golem.hands().contents() + " at " + h.relativePos(golem.blockPosition())).toList()));
    }

    private static ItemStack ledger(String... known) {
        ItemStack ledger = new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.parse("cultivar:botanical_ledger")));
        for (String species : known) LedgerItem.record(ledger, plant(species));
        return ledger;
    }

    private static void stocksTrials(GameTestHelper h) {
        chest(h, seeds(h, "wheat", true, 8), seeds(h, "potato", true, 8));
        BlockPos at = new BlockPos(8, 1, 7);
        h.setBlock(at, TrialModule.TRIAL_BED.get());
        h.setBlock(at.east(), TrialModule.TRIAL_BED.get());
        var bed = h.getBlockEntity(at, TrialBedBlockEntity.class);
        bed.inventory.setStackInSlot(TrialBedBlockEntity.LEDGER, ledger());
        work(h, Bloodforge.id("breeder"));
        h.succeedWhen(() -> check(h, !bed.untested().isEmpty(), "both parents should be stocked"));
    }

    private static void breeds(GameTestHelper h) {
        var chest = chest(h, seeds(h, "wheat", true, 3), seeds(h, "potato", true, 3));
        BlockPos corner = new BlockPos(7, 1, 7);
        CropBlockEntity[] producers = new CropBlockEntity[2];
        PlanterBedBlockEntity bed = null;
        int found = 0;
        for (BlockPos pos : BlockPos.betweenClosed(corner, corner.offset(1, 0, 1))) {
            h.setBlock(pos, PlanterBedModule.BED.get());
            bed = h.getBlockEntity(pos, PlanterBedBlockEntity.class);
            bed.setSoil(Blocks.FARMLAND.defaultBlockState());
            BlockPos ground = h.absolutePos(pos);
            boolean frame = ((ground.getX() + ground.getZ()) & 1) == 1;
            h.setBlock(pos.above(), CropModule.TIMBER_TRELLIS.get().defaultBlockState().setValue(TrellisBlock.CROSS, frame));
            if (!frame) producers[found++] = h.getBlockEntity(pos.above(), CropBlockEntity.class);
        }
        bed.setPlotMode(BedMode.BREED);
        bed.inventory.setStackInSlot(PlanterBedBlockEntity.OUT_START, seeds(h, "carrot", false, 1));
        BlockPos trial = new BlockPos(2, 1, 8);
        h.setBlock(trial, TrialModule.TRIAL_BED.get());
        h.getBlockEntity(trial, TrialBedBlockEntity.class).inventory.setStackInSlot(TrialBedBlockEntity.LEDGER, ledger("wheat", "potato", "beetroot"));
        work(h, Bloodforge.id("breeder"));
        h.succeedWhen(() -> {
            check(h, producers[0].hasPlant() && producers[1].hasPlant(), "parents not planted");
            check(h, !producers[0].genome().species().equals(producers[1].genome().species()), "both parents are the same plant");
            check(h, count(chest, seeds(h, "carrot", false, 1)) == 1, "child not collected");
        });
    }

    private static void featuresLoad(GameTestHelper h) {
        var server = h.getLevel().getServer();
        for (String seal : new String[]{"seal_gardener", "seal_breeder"}) {
            check(h, server.getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Bloodforge.id("infusion/" + seal))).isPresent(), seal + " has no recipe");
            check(h, h.getLevel().registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY).containsKey(Bloodforge.id(seal)), seal + " has no research");
        }
        BlockPos at = new BlockPos(3, 1, 7);
        Genome wheat = genome(h, "wheat");
        trellis(h, at).plant(wheat, wheat.species().value().matureStage());
        check(h, CropUtils.isGrownCrop(h.getLevel(), h.absolutePos(at)), "ripe crop not seen");
        Feature.GOLEM_HARVEST.set(false);
        boolean seen = CropUtils.isGrownCrop(h.getLevel(), h.absolutePos(at));
        Feature.GOLEM_HARVEST.set(true);
        check(h, !seen, "switched off, golems should leave it");
        h.succeed();
    }
}
