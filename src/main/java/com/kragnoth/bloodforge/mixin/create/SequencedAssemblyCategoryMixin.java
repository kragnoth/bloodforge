package com.kragnoth.bloodforge.mixin.create;

import com.kragnoth.bloodforge.line.StepRecipe;
import com.simibubi.create.compat.jei.SequencedAssemblyCategory;
import com.simibubi.create.content.processing.sequenced.SequencedAssemblyRecipe;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.crafting.RecipeHolder;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(SequencedAssemblyCategory.class)
abstract class SequencedAssemblyCategoryMixin {
    @Inject(method = "setRecipe(Lmezz/jei/api/gui/builder/IRecipeLayoutBuilder;Lnet/minecraft/world/item/crafting/RecipeHolder;Lmezz/jei/api/recipe/IFocusGroup;)V", at = @At("TAIL"))
    private void bloodforge$stations(IRecipeLayoutBuilder builder, RecipeHolder<SequencedAssemblyRecipe> holder, IFocusGroup focuses, CallbackInfo ci) {
        var sequence = holder.value().getSequence();
        int x = (SequencedAssemblyCategory.WIDTH - sequence.size() * 28 + 3) / 2;
        for (SequencedRecipe<?> step : sequence) {
            if (step.getRecipe() instanceof StepRecipe recipe) {
                builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, x + 4, 50)
                        .add(BuiltInRegistries.ITEM.getValue(recipe.kind().station).getDefaultInstance())
                        .addRichTooltipCallback((view, tooltip) -> tooltip.add(recipe.getDescriptionForAssembly()));
            }
            x += 28;
        }
    }
}
