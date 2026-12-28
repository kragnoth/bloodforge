package com.kragnoth.bloodforge.gametest;

import com.kragnoth.bloodforge.Bloodforge;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.constants.VanillaTypes;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

@JeiPlugin
public final class JeiShots implements IModPlugin {
    private static IJeiRuntime runtime;

    @Override
    public ResourceLocation getPluginUid() {
        return Bloodforge.id("shots");
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime available) {
        runtime = available;
    }

    static void plan(List<Item> items, BiConsumer<Integer, Runnable> step, Consumer<String> shot) {
        for (Item item : items) {
            String name = BuiltInRegistries.ITEM.getKey(item).getPath();
            step.accept(5, () -> {
                var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(item));
                var manager = runtime.getRecipeManager();
                var pages = manager.createRecipeCategoryLookup().limitFocus(List.of(focus)).get()
                        .map(category -> category.getRecipeType().getUid() + "=" + manager.createRecipeLookup(category.getRecipeType()).limitFocus(List.of(focus)).get().count()).toList();
                ClientShots.LOG.info("[shots] jei {}: {}", name, pages);
                if (!pages.isEmpty()) runtime.getRecipesGui().show(focus);
            });
            step.accept(1, () -> shot.accept("jei_" + name));
        }
    }
}
