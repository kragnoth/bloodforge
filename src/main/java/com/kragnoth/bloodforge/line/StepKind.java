package com.kragnoth.bloodforge.line;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Locale;

public enum StepKind implements IRecipeTypeInfo {
    CHALK_CIRCLE(Feature.CHALK_CIRCLES, "neovitae:arcane_scribe_tool"),
    HELLFIRE_GATE(Feature.HELLFIRE_GATE, "neovitae:hellfire_forge"),
    PEDESTAL(Feature.PEDESTAL_STATION, "thaumaturge:pedestal_arcane");

    public final Feature feature;
    /** The item JEI shows for this step. */
    public final Identifier station;
    private final RecipeType<StepRecipe> type;
    private final RecipeSerializer<StepRecipe> serializer;

    StepKind(Feature feature, String station) {
        this.feature = feature;
        this.station = Identifier.parse(station);
        this.type = RecipeType.simple(getId());
        this.serializer = new RecipeSerializer<>(ProcessingRecipe.<StepParams, StepRecipe>codec(params -> new StepRecipe(this, params), StepParams.CODEC),
                ProcessingRecipe.<StepParams, StepRecipe>streamCodec(params -> new StepRecipe(this, params), StepParams.STREAM_CODEC));
    }

    @Override
    public Identifier getId() {
        return Bloodforge.id(name().toLowerCase(Locale.ROOT));
    }

    @Override
    public RecipeSerializer<StepRecipe> getSerializer() {
        return serializer;
    }

    @Override
    public RecipeType<StepRecipe> getType() {
        return type;
    }
}
