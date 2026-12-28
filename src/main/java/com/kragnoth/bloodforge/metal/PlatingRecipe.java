package com.kragnoth.bloodforge.metal;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.PlacementInfo;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleSmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Optional;

/** Marks whatever suit piece lies on the smithing table with an alloy and leaves the rest of it alone. */
public final class PlatingRecipe extends SimpleSmithingRecipe {
    private static final MapCodec<PlatingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
            Recipe.CommonInfo.MAP_CODEC.forGetter(recipe -> recipe.commonInfo),
            Ingredient.CODEC.fieldOf("template").forGetter(recipe -> recipe.template),
            Ingredient.CODEC.fieldOf("base").forGetter(recipe -> recipe.base),
            Ingredient.CODEC.fieldOf("addition").forGetter(recipe -> recipe.addition),
            Alloy.CODEC.fieldOf("alloy").forGetter(recipe -> recipe.alloy)).apply(i, PlatingRecipe::new));
    private static final StreamCodec<RegistryFriendlyByteBuf, PlatingRecipe> STREAM_CODEC = StreamCodec.composite(
            Recipe.CommonInfo.STREAM_CODEC, recipe -> recipe.commonInfo,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.template,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.base,
            Ingredient.CONTENTS_STREAM_CODEC, recipe -> recipe.addition,
            ByteBufCodecs.idMapper(i -> Alloy.values()[i], Alloy::ordinal), recipe -> recipe.alloy, PlatingRecipe::new);
    static final RecipeSerializer<PlatingRecipe> SERIALIZER = new RecipeSerializer<>(CODEC, STREAM_CODEC);

    private final Ingredient template;
    private final Ingredient base;
    private final Ingredient addition;
    private final Alloy alloy;

    private PlatingRecipe(CommonInfo info, Ingredient template, Ingredient base, Ingredient addition, Alloy alloy) {
        super(info);
        this.template = template;
        this.base = base;
        this.addition = addition;
        this.alloy = alloy;
    }

    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return super.matches(input, level) && input.base().get(SuitPlating.PLATING) != alloy;
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input) {
        return plated(input.base());
    }

    public ItemStack plated(ItemStack suit) {
        ItemStack result = suit.copyWithCount(1);
        result.set(SuitPlating.PLATING, alloy);
        return result;
    }

    @Override
    public Optional<Ingredient> templateIngredient() {
        return Optional.of(template);
    }

    @Override
    public Ingredient baseIngredient() {
        return base;
    }

    @Override
    public Optional<Ingredient> additionIngredient() {
        return Optional.of(addition);
    }

    @Override
    public RecipeSerializer<PlatingRecipe> getSerializer() {
        return SERIALIZER;
    }

    @Override
    protected PlacementInfo createPlacementInfo() {
        return PlacementInfo.create(List.of(template, base, addition));
    }
}
