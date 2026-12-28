package com.kragnoth.bloodforge.metal;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SmithingRecipe;
import net.minecraft.world.item.crafting.SmithingRecipeInput;
import net.minecraft.world.level.Level;

/** Marks whatever suit piece lies on the smithing table with an alloy and leaves the rest of it alone. */
public record PlatingRecipe(Ingredient template, Ingredient base, Ingredient addition, Alloy alloy) implements SmithingRecipe {
    @Override
    public boolean matches(SmithingRecipeInput input, Level level) {
        return template.test(input.template()) && base.test(input.base()) && addition.test(input.addition()) && input.base().get(SuitPlating.PLATING) != alloy;
    }

    @Override
    public ItemStack assemble(SmithingRecipeInput input, HolderLookup.Provider registries) {
        return plated(input.base());
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        ItemStack[] suits = base.getItems();
        return suits.length == 0 ? ItemStack.EMPTY : plated(suits[0]);
    }

    public ItemStack plated(ItemStack suit) {
        ItemStack result = suit.copyWithCount(1);
        result.set(SuitPlating.PLATING, alloy);
        return result;
    }

    @Override
    public boolean isTemplateIngredient(ItemStack stack) {
        return template.test(stack);
    }

    @Override
    public boolean isBaseIngredient(ItemStack stack) {
        return base.test(stack);
    }

    @Override
    public boolean isAdditionIngredient(ItemStack stack) {
        return addition.test(stack);
    }

    @Override
    public RecipeSerializer<PlatingRecipe> getSerializer() {
        return Serializer.INSTANCE;
    }

    enum Serializer implements RecipeSerializer<PlatingRecipe> {
        INSTANCE;

        private static final MapCodec<PlatingRecipe> CODEC = RecordCodecBuilder.mapCodec(i -> i.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("template").forGetter(PlatingRecipe::template),
                Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(PlatingRecipe::base),
                Ingredient.CODEC_NONEMPTY.fieldOf("addition").forGetter(PlatingRecipe::addition),
                Alloy.CODEC.fieldOf("alloy").forGetter(PlatingRecipe::alloy)).apply(i, PlatingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, PlatingRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, PlatingRecipe::template,
                Ingredient.CONTENTS_STREAM_CODEC, PlatingRecipe::base,
                Ingredient.CONTENTS_STREAM_CODEC, PlatingRecipe::addition,
                ByteBufCodecs.idMapper(i -> Alloy.values()[i], Alloy::ordinal), PlatingRecipe::alloy, PlatingRecipe::new);

        @Override
        public MapCodec<PlatingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, PlatingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
