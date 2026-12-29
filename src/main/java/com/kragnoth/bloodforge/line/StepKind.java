package com.kragnoth.bloodforge.line;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.mojang.serialization.DataResult;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Locale;
import java.util.Set;

public enum StepKind implements IRecipeTypeInfo {
    CHALK_CIRCLE(Feature.CHALK_CIRCLES, "neovitae:arcane_scribe_tool"),
    HELLFIRE_GATE(Feature.HELLFIRE_GATE, "neovitae:hellfire_forge"),
    PEDESTAL(Feature.PEDESTAL_STATION, "thaumaturge:pedestal_arcane"),
    HEPHAESTUS_FORGE(Feature.HEPHAESTUS_FORGE, "forbidden_arcanus:hephaestus_forge");

    static final Identifier BLOOD = Identifier.fromNamespaceAndPath("neovitae", "blood");
    private static final Set<String> SPIRITUS = Set.of("raw", "ruina", "nihilum", "invictus", "vindicta");
    static final Set<String> ESSENCES = Set.of("aureal", "ectoplasm", "blood", "experience");

    public final Feature feature;
    /** The item JEI shows for this step. */
    public final Identifier station;
    private final RecipeType<StepRecipe> type;
    private final RecipeSerializer<StepRecipe> serializer;

    StepKind(Feature feature, String station) {
        this.feature = feature;
        this.station = Identifier.parse(station);
        this.type = RecipeType.simple(getId());
        this.serializer = new RecipeSerializer<>(ProcessingRecipe.<StepParams, StepRecipe>codec(params -> new StepRecipe(this, params), StepParams.CODEC).validate(this::check),
                ProcessingRecipe.<StepParams, StepRecipe>streamCodec(params -> new StepRecipe(this, params), StepParams.STREAM_CODEC));
    }

    private DataResult<StepRecipe> check(StepRecipe recipe) {
        var price = recipe.price().keySet();
        boolean valid = switch (this) {
            case CHALK_CIRCLE -> price.equals(Set.of(BLOOD));
            case HELLFIRE_GATE -> price.size() == 1 && price.stream().allMatch(id -> id.getNamespace().equals("neovitae") && SPIRITUS.contains(id.getPath()));
            case PEDESTAL -> !price.isEmpty();
            case HEPHAESTUS_FORGE -> recipe.tier() <= 5 && !price.isEmpty()
                    && price.stream().allMatch(id -> id.getNamespace().equals("forbidden_arcanus") && ESSENCES.contains(id.getPath()));
        };
        return valid ? DataResult.success(recipe) : DataResult.error(() -> getId() + " can't take the price " + price + ": it needs " + switch (this) {
            case CHALK_CIRCLE -> BLOOD;
            case HELLFIRE_GATE -> "one kind of Spiritus, such as neovitae:raw";
            case PEDESTAL -> "at least one aspect";
            case HEPHAESTUS_FORGE -> "essences, such as forbidden_arcanus:aureal, and a tier of 5 at most";
        });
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
