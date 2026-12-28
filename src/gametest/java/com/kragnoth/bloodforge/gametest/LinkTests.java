package com.kragnoth.bloodforge.gametest;

import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import com.simibubi.create.foundation.utility.BlockHelper;
import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.kragnoth.bloodforge.links.BloodArbor;
import com.kragnoth.bloodforge.links.RitualGears;
import com.kragnoth.cultivar.api.CultivarRegistries;
import com.kragnoth.hallmarked.inlay.Inlays;
import com.kragnoth.lineshaft.feature.castingvat.CastingData;
import com.leclowndu93150.thaumaturge.content.infusion.InfusionStabilitySurvey;
import com.mojang.authlib.GameProfile;
import com.simibubi.create.content.kinetics.base.KineticBlockEntity;
import com.tarbound.network.TarNetwork;
import dev.blightworks.block.grinder.GrinderHeadBlockEntity;
import dev.blightworks.block.grinder.GrinderService;
import dev.blightworks.block.loam.LoamConversion;
import dev.blightworks.block.loam.LoamKind;
import dev.blightworks.spawn.SpawnService;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.TagKey;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.common.util.FakePlayer;

import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

final class LinkTests {
    private static final BlockPos MIDDLE = new BlockPos(5, 1, 5);

    private LinkTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("link_loams", LinkTests::loams);
        tests.put("link_blood_arbor", LinkTests::arbor);
        tests.put("link_ritual_gears", LinkTests::gears);
        tests.put("link_votive_infusion", LinkTests::votive);
        tests.put("link_data_loads", LinkTests::data);
    }

    private static void check(GameTestHelper h, boolean ok, String message) {
        h.assertTrue(ok, Component.literal(message));
    }

    private static Item item(String id) {
        return BuiltInRegistries.ITEM.getValue(Identifier.parse(id));
    }

    private static void block(GameTestHelper h, BlockPos at, String id) {
        h.setBlock(at, BuiltInRegistries.BLOCK.getValue(Identifier.parse(id)));
    }

    private static void loams(GameTestHelper h) {
        for (String[] loam : new String[][] {{"tainted_loam", "thaumaturge:tainted_goo", "thaumaturge"}, {"demon_loam", "neovitae:raw_crystal_shard", "neovitae"}}) {
            block(h, MIDDLE, "bloodforge:" + loam[0]);
            var found = SpawnService.candidates(h.getLevel(), h.absolutePos(MIDDLE), LoamKind.GRAVE).keySet();
            check(h, found.size() == 4 && found.stream().allMatch(type -> EntityType.getKey(type).getNamespace().equals(loam[2])), loam[0] + " raises " + found);
            check(h, BuiltInRegistries.BLOCK.getKey(LoamConversion.conversions().get(item(loam[1]))).getPath().equals(loam[0]), loam[0] + " conversion");
        }
        block(h, MIDDLE, "blightworks:grave_loam");
        check(h, SpawnService.candidates(h.getLevel(), h.absolutePos(MIDDLE), LoamKind.GRAVE).keySet().stream().noneMatch(type -> EntityType.getKey(type).getNamespace().equals("neovitae")), "grave loam changed");
        h.succeed();
    }

    private static void arbor(GameTestHelper h) {
        var level = h.getLevel();
        block(h, MIDDLE, "blightworks:grinder_head");
        block(h, MIDDLE.offset(3, 0, 0), "neovitae:ara_vitae");
        BlockPos at = h.absolutePos(MIDDLE);
        var head = (GrinderHeadBlockEntity) level.getBlockEntity(at);
        ServerPlayer player = new FakePlayer(level, new GameProfile(UUID.randomUUID(), "miller"));
        player.snapTo(Vec3.atCenterOf(at));
        player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item("bloodforge:blood_arbor")));
        CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, at, new BlockHitResult(Vec3.atCenterOf(at), Direction.UP, at, false));
        check(h, BloodArbor.isFitted(head) && player.getMainHandItem().isEmpty(), "not fitted");
        BlockPos copy = at.above(3);
        BlockHelper.placeSchematicBlock(level, level.getBlockState(at), copy, ItemStack.EMPTY, BlockHelper.prepareBlockEntityData(level, level.getBlockState(at), head));
        check(h, !BloodArbor.isFitted((GrinderHeadBlockEntity) level.getBlockEntity(copy)), "a schematic copied the arbor");
        level.removeBlock(copy, false);
        head.loadWithComponents(TagValueInput.create(ProblemReporter.DISCARDING, level.registryAccess(), head.saveWithFullMetadata(level.registryAccess())));
        check(h, BloodArbor.isFitted(head), "arbor lost on reload");
        AABB box = new AABB(at).inflate(4);
        h.runAfterDelay(5, () -> {
            var altar = (AraVitaeTile) level.getBlockEntity(at.offset(3, 0, 0));
            check(h, blood(altar) == 0, "altar not empty");
            grind(h, at, box);
            check(h, blood(altar) > 0, "no blood in the altar");
            check(h, items(h, box).isEmpty() && emptyHead(h, at), "loot left over");
            level.removeBlock(at.offset(3, 0, 0), false);
            level.destroyBlock(at, false);
            check(h, items(h, box).stream().anyMatch(drop -> drop.getItem().is(item("bloodforge:blood_arbor"))), "the arbor was lost with the head");
            items(h, box).forEach(ItemEntity::discard);
            h.succeed();
        });
    }

    private static boolean emptyHead(GameTestHelper h, BlockPos at) {
        var stored = h.getLevel().getCapability(Capabilities.Item.BLOCK, at, null);
        for (int slot = 0; slot < stored.size(); slot++) if (stored.getAmountAsLong(slot) > 0) return false;
        return true;
    }

    private static int blood(AraVitaeTile altar) {
        return altar.getMainTank() + altar.getInputTank();
    }

    private static List<ItemEntity> items(GameTestHelper h, AABB box) {
        return h.getLevel().getEntitiesOfClass(ItemEntity.class, box);
    }

    private static void grind(GameTestHelper h, BlockPos at, AABB box) {
        var level = h.getLevel();
        var victim = EntityType.IRON_GOLEM.create(level, EntitySpawnReason.COMMAND);
        victim.snapTo(Vec3.atBottomCenterOf(at.above()));
        level.addFreshEntity(victim);
        var head = (GrinderHeadBlockEntity) level.getBlockEntity(at);
        int killed = GrinderService.grind(level, box, Vec3.atCenterOf(at), 1000, com.simibubi.create.content.logistics.filter.FilterItemStack.empty(), mob -> mob == victim,
                GrinderService.headSink(level, at, head.upgrades()));
        check(h, killed == 1, "nothing ground");
    }

    private static void gears(GameTestHelper h) {
        var level = h.getLevel();
        BlockPos stone = h.absolutePos(MIDDLE);
        float[] speeds = {16, -32, 16, -32};
        Direction[] sides = {Direction.NORTH, Direction.EAST, Direction.SOUTH, Direction.WEST};
        for (int i = 0; i < 4; i++) {
            BlockPos at = MIDDLE.relative(sides[i], 3);
            block(h, at, "lineshaft:glyph_ring");
            ((KineticBlockEntity) level.getBlockEntity(h.absolutePos(at))).setSpeed(speeds[i]);
        }
        check(h, RitualGears.aligned(level, stone), "not aligned at 1:2");
        var south = (KineticBlockEntity) level.getBlockEntity(stone.relative(Direction.SOUTH, 3));
        south.setSpeed(-16);
        check(h, !RitualGears.aligned(level, stone), "aligned with a ring turning the wrong way");
        south.setSpeed(0);
        check(h, !RitualGears.aligned(level, stone), "aligned with a still ring");
        h.succeed();
    }

    private static void votive(GameTestHelper h) {
        block(h, MIDDLE.west(2), "tarbound:votive_skull");
        check(h, InfusionStabilitySurvey.isStabiliser(h.getLevel(), h.absolutePos(MIDDLE.west(2))), "votive skulls don't steady");
        h.setBlock(MIDDLE, Blocks.DIRT);
        check(h, !InfusionStabilitySurvey.isStabiliser(h.getLevel(), h.absolutePos(MIDDLE)), "dirt steadies");
        h.succeed();
    }

    private static void data(GameTestHelper h) {
        var level = h.getLevel();
        for (String alloy : List.of("blood_steel", "sanguine_thaumium", "auric_thaumium", "voidforged", "primordial")) {
            check(h, Inlays.STORE.get("bloodforge.inlay." + alloy) != null, alloy + " inlay");
            check(h, CastingData.get(level).metals().containsKey(alloy), alloy + " in the vat");
            check(h, CastingData.get(level).casts().stream().anyMatch(cast -> cast.fluid().equals(alloy) && new ItemStack(cast.result()).is(item("bloodforge:" + alloy + "_ingot"))), alloy + " cast");
            recipe(h, "links/hammering/" + alloy + "_plates");
            check(h, new ItemStack(item("bloodforge:" + alloy + "_ingot")).is(TagKey.create(Registries.ITEM, Identifier.parse("demiurges_cradle:archetype_blacklist"))), alloy + " can be copied");
        }
        recipe(h, "links/blood_arbor");
        recipe(h, "links/blood_meal");
        var plants = level.registryAccess().lookupOrThrow(CultivarRegistries.PLANT);
        for (String plant : List.of("sanguine_lily", "aura_bloom")) {
            check(h, plants.get(ResourceKey.create(CultivarRegistries.PLANT, Identifier.parse("bloodforge:" + plant))).isPresent(), plant);
        }
        check(h, level.registryAccess().lookupOrThrow(CultivarRegistries.MUTATION).listElements().filter(cross -> cross.key().identifier().getNamespace().equals("bloodforge")).count() == 2, "crosses");
        check(h, com.kragnoth.cultivar.content.core.lookup.FertilizerLookup.forItem(level, new ItemStack(item("bloodforge:blood_meal"))).isPresent(), "blood meal");
        for (String filler : List.of("create:limestone", "hephaestus:seared_cobble", "cultivar:seed_meal")) check(h, TarNetwork.seepCost(new ItemStack(item(filler))) > 0, filler + " in the seep");
        check(h, TarNetwork.seepCost(new ItemStack(Items.COBBLESTONE)) == 2, "the seep's own list changed");
        check(h, TarNetwork.seepCost(new ItemStack(item("create:ochrum"))) == 0, "the seep makes ore");
        h.succeed();
    }

    private static void recipe(GameTestHelper h, String name) {
        check(h, h.getLevel().recipeAccess().byKey(ResourceKey.create(Registries.RECIPE, Identifier.parse("bloodforge:" + name))).isPresent(), name + " recipe");
    }
}
