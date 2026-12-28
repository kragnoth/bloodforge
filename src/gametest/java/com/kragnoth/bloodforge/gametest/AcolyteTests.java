package com.kragnoth.bloodforge.gametest;

import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.datacomponent.Binding;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.kragnoth.bloodforge.Bloodforge;
import com.leclowndu93150.thaumaturge.api.research.IResearchEntry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;

import java.util.Map;
import java.util.UUID;
import java.util.function.Consumer;

import static com.kragnoth.bloodforge.gametest.Golems.check;
import static com.kragnoth.bloodforge.gametest.Golems.chest;
import static com.kragnoth.bloodforge.gametest.Golems.count;
import static com.kragnoth.bloodforge.gametest.Golems.work;

final class AcolyteTests {
    private static final BlockPos ALTAR = new BlockPos(8, 1, 7);
    /** The altar looks at its runes every 100 ticks. */
    private static final int RUNES_SEEN = 110;

    private AcolyteTests() {}

    static void add(Map<String, Consumer<GameTestHelper>> tests) {
        tests.put("golem_acolyte_makes_slates", AcolyteTests::makesSlates);
        tests.put("golem_acolyte_follows_the_chain", AcolyteTests::followsChain);
        tests.put("golem_acolyte_holds_what_is_done", AcolyteTests::holdsWhatIsDone);
        tests.put("golem_acolyte_waits_for_blood", AcolyteTests::waitsForBlood);
        tests.put("golem_acolyte_minds_the_tier", AcolyteTests::mindsTier);
        tests.put("golem_acolyte_never_interrupts", AcolyteTests::neverInterrupts);
        tests.put("golem_acolyte_leaves_bound_orbs", AcolyteTests::leavesBoundOrbs);
        tests.put("golem_acolyte_loads", AcolyteTests::loads);
    }

    private static ItemStack item(String name) {
        return new ItemStack(BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("neovitae", name)));
    }

    private static Block block(String name) {
        return BuiltInRegistries.BLOCK.getValue(Identifier.fromNamespaceAndPath("neovitae", name));
    }

    private static AraVitaeTile altar(GameTestHelper h, boolean runes, int blood) {
        h.setBlock(ALTAR, block("ara_vitae"));
        for (BlockPos pos : BlockPos.betweenClosed(ALTAR.offset(-1, -1, -1), ALTAR.offset(1, -1, 1))) {
            if (runes && !pos.equals(ALTAR.below())) h.setBlock(pos.immutable(), block("rune_blank"));
        }
        AraVitaeTile altar = h.getBlockEntity(ALTAR, AraVitaeTile.class);
        altar.addSacrificeEV(blood, false);
        return altar;
    }

    private static void order(GameTestHelper h, int limit, String... results) {
        var filter = work(h, Bloodforge.id("acolyte")).filter().orElseThrow();
        for (int i = 0; i < results.length; i++) {
            filter.setStack(i, item(results[i]));
            filter.setLimit(i, limit);
        }
    }

    /** Two are asked for, and neither becomes the next slate on the way. */
    private static void makesSlates(GameTestHelper h) {
        var altar = altar(h, true, 10000);
        var chest = chest(h, new ItemStack(Items.DEEPSLATE, 4));
        h.runAfterDelay(RUNES_SEEN, () -> {
            check(h, altar.getTier() == 1, "altar has tier " + altar.getTier());
            order(h, 2, "tabula_rasa");
        });
        h.runAfterDelay(1000, () -> {
            check(h, count(chest, item("tabula_rasa")) == 2, "slates: " + count(chest, item("tabula_rasa")) + ", altar has " + altar.inv.getStackInSlot(0));
            check(h, count(chest, new ItemStack(Items.DEEPSLATE)) == 2, "deepslate left: " + count(chest, new ItemStack(Items.DEEPSLATE)));
            check(h, altar.inv.getStackInSlot(0).isEmpty(), "altar not cleared");
            h.succeed();
        });
    }

    private static void followsChain(GameTestHelper h) {
        altar(h, true, 10000);
        var chest = chest(h, new ItemStack(Items.DEEPSLATE, 1));
        h.runAfterDelay(RUNES_SEEN, () -> order(h, 1, "tabula_rasa", "tabula_robur"));
        h.succeedWhen(() -> check(h, count(chest, item("tabula_robur")) == 1, "no reinforced slate yet"));
    }

    /** With the chest full, a listed slate waits on the altar instead of becoming the next one. */
    private static void holdsWhatIsDone(GameTestHelper h) {
        var altar = altar(h, true, 10000);
        var chest = chest(h);
        for (int i = 0; i < chest.getContainerSize(); i++) chest.setItem(i, new ItemStack(Items.STONE, 64));
        h.runAfterDelay(RUNES_SEEN, () -> {
            altar.inv.setStackInSlot(0, item("tabula_rasa"));
            altar.setActive(false);
            altar.setCooldownAfterCrafting(30);
            order(h, 0, "tabula_rasa");
        });
        h.runAfterDelay(400, () -> {
            check(h, altar.inv.getStackInSlot(0).is(item("tabula_rasa").getItem()) && !altar.isActive(), "altar went on: " + altar.inv.getStackInSlot(0));
            chest.setItem(0, ItemStack.EMPTY);
        });
        h.runAfterDelay(401, () -> h.succeedWhen(() -> check(h, count(chest, item("tabula_rasa")) == 1, "not stored yet")));
    }

    private static void waitsForBlood(GameTestHelper h) {
        var altar = altar(h, false, 900);
        var chest = chest(h, new ItemStack(Items.DEEPSLATE, 1));
        order(h, 0, "tabula_rasa");
        h.runAfterDelay(200, () -> {
            check(h, count(chest, new ItemStack(Items.DEEPSLATE)) == 1, "started without the blood to finish");
            altar.addSacrificeEV(3000, false);
        });
        h.runAfterDelay(201, () -> h.succeedWhen(() -> check(h, count(chest, item("tabula_rasa")) == 1, "no slate yet")));
    }

    private static void mindsTier(GameTestHelper h) {
        var altar = altar(h, false, 10000);
        var chest = chest(h, item("tabula_rasa"));
        order(h, 0, "tabula_robur");
        h.runAfterDelay(300, () -> {
            check(h, count(chest, item("tabula_rasa")) == 1 && altar.inv.getStackInSlot(0).isEmpty(), "brought to an altar that's too small");
            h.succeed();
        });
    }

    /** A listed slate already turning into the next one is left to it, and the unlisted result stays put. */
    private static void neverInterrupts(GameTestHelper h) {
        var altar = altar(h, true, 10000);
        var chest = chest(h, new ItemStack(Items.DEEPSLATE, 1));
        h.runAfterDelay(RUNES_SEEN, () -> {
            altar.inv.setStackInSlot(0, item("tabula_rasa"));
            altar.checkAction();
            order(h, 0, "tabula_rasa");
        });
        h.runAfterDelay(800, () -> {
            check(h, altar.inv.getStackInSlot(0).is(item("tabula_robur").getItem()), "altar has " + altar.inv.getStackInSlot(0));
            check(h, count(chest, item("tabula_rasa")) == 0 && count(chest, new ItemStack(Items.DEEPSLATE)) == 1, "the chest changed");
            h.succeed();
        });
    }

    private static void leavesBoundOrbs(GameTestHelper h) {
        var altar = altar(h, false, 0);
        chest(h);
        ItemStack orb = item("blood_orb_weak");
        orb.set(NVDataComponents.BINDING.get(), new Binding(UUID.nameUUIDFromBytes("owner".getBytes()), "owner"));
        altar.inv.setStackInSlot(0, orb);
        order(h, 0, "blood_orb_weak");
        h.runAfterDelay(200, () -> {
            check(h, !altar.inv.getStackInSlot(0).isEmpty(), "someone's orb was taken");
            h.succeed();
        });
    }

    private static void loads(GameTestHelper h) {
        check(h, h.getLevel().getServer().getRecipeManager().byKey(ResourceKey.create(Registries.RECIPE, Bloodforge.id("infusion/seal_acolyte"))).isPresent(), "no recipe");
        check(h, h.getLevel().registryAccess().lookupOrThrow(IResearchEntry.REGISTRY_KEY).containsKey(Bloodforge.id("seal_acolyte")), "no research");
        h.succeed();
    }
}
