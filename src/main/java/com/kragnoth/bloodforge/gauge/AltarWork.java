package com.kragnoth.bloodforge.gauge;

import com.breakinblocks.neovitae.api.recipe.AraVitaeRecipe;
import com.breakinblocks.neovitae.common.blockentity.AraVitaeTile;
import com.breakinblocks.neovitae.common.datacomponent.Binding;
import com.breakinblocks.neovitae.common.datacomponent.NVDataComponents;
import com.breakinblocks.neovitae.common.datamap.NVDataMaps;
import com.breakinblocks.neovitae.common.recipe.NVRecipes;
import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

import java.util.Locale;

/** What an altar can do with the item in it. Only the server knows the recipes, so this is sent along with the altar. */
public record AltarWork(Kind kind, int tier, int blood) {
    public enum Kind implements StringRepresentable {
        IDLE, RECIPE, LOW_TIER, NO_RECIPE;

        @Override
        public String getSerializedName() {
            return name().toLowerCase(Locale.ROOT);
        }
    }

    public static final Codec<AltarWork> CODEC = RecordCodecBuilder.create(i -> i.group(
            StringRepresentable.fromEnum(Kind::values).fieldOf("kind").forGetter(AltarWork::kind),
            Codec.INT.fieldOf("tier").forGetter(AltarWork::tier),
            Codec.INT.fieldOf("blood").forGetter(AltarWork::blood)).apply(i, AltarWork::new));

    private static final AltarWork IDLE = new AltarWork(Kind.IDLE, 0, 0);
    private static final AltarWork NO_RECIPE = new AltarWork(Kind.NO_RECIPE, 0, 0);

    public static AltarWork of(ServerLevel level, AraVitaeTile altar) {
        ItemStack stack = altar.inv.getStackInSlot(0);
        if (stack.isEmpty() || isLinkedOrb(stack)) return IDLE;
        AraVitaeRecipe recipe = altar.getCurrentRecipe();
        if (recipe == null || !recipe.getInput().test(stack)) recipe = find(level, stack, altar.getTier());
        if (recipe == null) return NO_RECIPE;
        Kind kind = recipe.getMinTier() > altar.getTier() ? Kind.LOW_TIER : Kind.RECIPE;
        return new AltarWork(kind, recipe.getMinTier(), recipe.getTotalBlood() * stack.getCount());
    }

    private static boolean isLinkedOrb(ItemStack stack) {
        return !stack.getOrDefault(NVDataComponents.BINDING, Binding.EMPTY).isEmpty() && stack.getItemHolder().getData(NVDataMaps.BLOOD_ORB_STATS) != null;
    }

    /** The recipe the altar would use, or else the one that needs the lowest tier. */
    private static AraVitaeRecipe find(ServerLevel level, ItemStack stack, int tier) {
        AraVitaeRecipe lowest = null;
        for (var holder : level.getRecipeManager().getAllRecipesFor(NVRecipes.ARA_VITAE_TYPE.get())) {
            AraVitaeRecipe recipe = holder.value();
            if (!recipe.getInput().test(stack)) continue;
            if (recipe.getMinTier() <= tier) return recipe;
            if (lowest == null || recipe.getMinTier() < lowest.getMinTier()) lowest = recipe;
        }
        return lowest;
    }

    public float progress(AraVitaeTile altar) {
        return kind == Kind.RECIPE && blood > 0 ? Math.clamp((float) altar.getProgress() / blood, 0, 1) : 0;
    }

    /** Blood still to be brought. What waits in the input buffer and the reserve flows in by itself. */
    public int missing(AraVitaeTile altar) {
        if (kind != Kind.RECIPE) return 0;
        long held = (long) altar.getProgress() + altar.getMainTank() + altar.getChargingTank() + altar.getInputTank() + altar.getReserveTank();
        return (int) Math.max(0, blood - held);
    }
}
