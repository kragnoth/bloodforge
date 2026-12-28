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

    /** The pages Bloodforge adds, and the sequenced assemblies that use its steps. */
    static void steps(BiConsumer<Integer, Runnable> step, Consumer<String> shot) {
        for (String name : List.of("bloodforge:chalk_circle", "bloodforge:hellfire_gate", "bloodforge:pedestal")) {
            step.accept(5, () -> runtime.getJeiHelpers().getRecipeType(net.minecraft.resources.ResourceLocation.parse(name)).ifPresentOrElse(
                    type -> runtime.getRecipesGui().showTypes(List.of(type)), () -> ClientShots.LOG.warn("[shots] no page {}", name)));
            step.accept(1, () -> shot.accept("step_" + name.substring(11)));
        }
        for (String name : List.of("last_lantern", "tabula_robur")) {
            step.accept(5, () -> {
                var item = BuiltInRegistries.ITEM.stream().filter(i -> BuiltInRegistries.ITEM.getKey(i).getPath().equals(name)).findFirst().orElseThrow();
                var focus = runtime.getJeiHelpers().getFocusFactory().createFocus(RecipeIngredientRole.OUTPUT, VanillaTypes.ITEM_STACK, new ItemStack(item));
                var manager = runtime.getRecipeManager();
                manager.createRecipeCategoryLookup().limitFocus(List.of(focus)).get().filter(c -> c.getRecipeType().getUid().getPath().equals("sequenced_assembly"))
                        .findFirst().ifPresentOrElse(c -> show(c, focus), () -> ClientShots.LOG.warn("[shots] {} has no assembly", name));
            });
            step.accept(1, () -> shot.accept("assembly_" + name));
        }
    }

    private static <T> void show(mezz.jei.api.recipe.category.IRecipeCategory<T> category, mezz.jei.api.recipe.IFocus<?> focus) {
        var recipes = runtime.getRecipeManager().createRecipeLookup(category.getRecipeType()).limitFocus(List.of(focus)).get().toList();
        runtime.getRecipesGui().showRecipes(category, recipes, List.of(focus));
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
