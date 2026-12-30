package com.kragnoth.bloodforge.line;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.foundation.recipe.IRecipeTypeInfo;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;

import java.util.Locale;
import java.util.Set;

public enum StepKind implements IRecipeTypeInfo {
    CHALK_CIRCLE(Feature.CHALK_CIRCLES, "neovitae:arcane_scribe_tool"),
    HELLFIRE_GATE(Feature.HELLFIRE_GATE, "neovitae:hellfire_forge"),
    PEDESTAL(Feature.PEDESTAL_STATION, "thaumaturge:pedestal_arcane"),
    HEPHAESTUS_FORGE(Feature.HEPHAESTUS_FORGE, "forbidden_arcanus:hephaestus_forge_tier_1");

    static final ResourceLocation BLOOD = ResourceLocation.fromNamespaceAndPath("neovitae", "blood");
    private static final Set<String> SPIRITUS = Set.of("raw", "ruina", "nihilum", "invictus", "vindicta");
    static final Set<String> ESSENCES = Set.of("aureal", "souls", "blood", "experience");

    public final Feature feature;
    /** The item JEI shows for this step. */
    public final ResourceLocation station;
    private final RecipeType<StepRecipe> type;
    private final RecipeSerializer<StepRecipe> serializer;

    StepKind(Feature feature, String station) {
        this.feature = feature;
        this.station = ResourceLocation.parse(station);
        this.type = RecipeType.simple(getId());
        this.serializer = new Serializer(ProcessingRecipe.<StepParams, StepRecipe>codec(params -> new StepRecipe(this, params), StepParams.CODEC).validate(this::check),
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
    public ResourceLocation getId() {
        return Bloodforge.id(name().toLowerCase(Locale.ROOT));
    }

    public RecipeType<StepRecipe> recipeType() {
        return type;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <T extends RecipeSerializer<?>> T getSerializer() {
        return (T) serializer;
    }

    @Override
    @SuppressWarnings("unchecked")
    public <I extends RecipeInput, R extends Recipe<I>> RecipeType<R> getType() {
        return (RecipeType<R>) (RecipeType<?>) type;
    }

    private record Serializer(MapCodec<StepRecipe> codec, StreamCodec<RegistryFriendlyByteBuf, StepRecipe> streamCodec) implements RecipeSerializer<StepRecipe> {}
}
