package com.kragnoth.bloodforge.metal;

import com.mojang.serialization.MapCodec;
import net.minecraft.core.HolderLookup;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.ShapelessRecipe;

/** A shapeless recipe that makes its first ingredient into something else: name, wear and enchantments stay. Later versions have this built in. */
final class RemakeRecipe extends ShapelessRecipe {
    static final RecipeSerializer<RemakeRecipe> SERIALIZER = new Serializer(
            RecipeSerializer.SHAPELESS_RECIPE.codec().xmap(RemakeRecipe::new, recipe -> recipe),
            RecipeSerializer.SHAPELESS_RECIPE.streamCodec().map(RemakeRecipe::new, recipe -> recipe));

    private RemakeRecipe(ShapelessRecipe recipe) {
        super(recipe.getGroup(), recipe.category(), recipe.getResultItem(null), recipe.getIngredients());
    }

    @Override
    public ItemStack assemble(CraftingInput input, HolderLookup.Provider registries) {
        ItemStack made = super.assemble(input, registries);
        for (ItemStack stack : input.items()) {
            if (getIngredients().getFirst().test(stack)) return stack.transmuteCopy(made.getItem(), made.getCount());
        }
        return made;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return SERIALIZER;
    }

    private record Serializer(MapCodec<RemakeRecipe> codec, StreamCodec<RegistryFriendlyByteBuf, RemakeRecipe> streamCodec) implements RecipeSerializer<RemakeRecipe> {}
}
