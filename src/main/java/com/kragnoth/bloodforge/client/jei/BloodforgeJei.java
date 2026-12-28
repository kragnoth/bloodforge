package com.kragnoth.bloodforge.client.jei;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.line.StepKind;
import com.kragnoth.bloodforge.line.StepRecipe;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.neoforged.fml.ModList;

import java.util.List;

@JeiPlugin
public class BloodforgeJei implements IModPlugin {
    @Override
    public Identifier getPluginUid() {
        return Bloodforge.id("jei");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        if (ModList.get().isLoaded("create")) Steps.categories(registration);
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        if (ModList.get().isLoaded("create")) Steps.recipes(registration);
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (ModList.get().isLoaded("create")) Steps.stations(registration);
    }

    private static final class Steps {
        private static IRecipeHolderType<StepRecipe> type(StepKind kind) {
            return IRecipeHolderType.create(kind.getType());
        }

        static void categories(IRecipeCategoryRegistration registration) {
            var gui = registration.getJeiHelpers().getGuiHelper();
            for (StepKind kind : StepKind.values()) {
                if (kind.feature.on()) registration.addRecipeCategories(new StepCategory(kind, type(kind), gui.createDrawableItemStack(StepCategory.station(kind))));
            }
        }

        static void recipes(IRecipeRegistration registration) {
            for (StepKind kind : StepKind.values()) {
                if (!kind.feature.on()) continue;
                List<RecipeHolder<StepRecipe>> recipes = List.copyOf(CreateRecipeAccess.<SingleRecipeInput, StepRecipe>clientByType(kind.getType()));
                registration.addRecipes(type(kind), recipes);
            }
        }

        static void stations(IRecipeCatalystRegistration registration) {
            for (StepKind kind : StepKind.values()) {
                if (kind.feature.on()) registration.addCraftingStation(type(kind), StepCategory.station(kind));
            }
        }
    }
}
