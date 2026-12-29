package com.kragnoth.bloodforge.client.jei;

import com.kragnoth.bloodforge.line.StepKind;
import com.kragnoth.bloodforge.line.StepRecipe;
import com.simibubi.create.content.processing.recipe.ProcessingOutput;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeIngredientRole;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;

class StepCategory extends AbstractRecipeCategory<RecipeHolder<StepRecipe>> {
    private final StepKind kind;

    StepCategory(StepKind kind, IRecipeHolderType<StepRecipe> type, IDrawable icon) {
        super(type, Component.translatable("bloodforge.jei." + kind.getId().getPath()), icon, 140, 46);
        this.kind = kind;
    }

    static ItemStack station(StepKind kind) {
        return BuiltInRegistries.ITEM.getValue(kind.station).getDefaultInstance();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, RecipeHolder<StepRecipe> holder, IFocusGroup focuses) {
        StepRecipe recipe = holder.value();
        builder.addInputSlot(5, 7).setStandardSlotBackground().add(recipe.getIngredients().getFirst());
        builder.addSlot(RecipeIngredientRole.CRAFTING_STATION, 31, 7).add(station(kind))
                .addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.translatable("bloodforge.jei." + kind.getId().getPath() + ".how").withStyle(ChatFormatting.GRAY)))
                .addRichTooltipCallback((view, tooltip) -> recipe.needs().forEach(need -> tooltip.add(need.copy().withStyle(ChatFormatting.GOLD))));
        int x = 86;
        for (ProcessingOutput output : recipe.getRollableResults()) {
            var slot = builder.addOutputSlot(x, 7).setStandardSlotBackground().add(output.getStack());
            if (output.getChance() < 1) {
                slot.addRichTooltipCallback((view, tooltip) -> tooltip.add(Component.literal(Math.round(output.getChance() * 100) + "%").withStyle(ChatFormatting.GOLD)));
            }
            x += 18;
        }
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, RecipeHolder<StepRecipe> holder, IFocusGroup focuses) {
        builder.addRecipeArrow().setPosition(54, 7);
    }

    @Override
    public void draw(RecipeHolder<StepRecipe> holder, IRecipeSlotsView slots, GuiGraphicsExtractor graphics, double mouseX, double mouseY) {
        var font = Minecraft.getInstance().font;
        Component price = holder.value().priceText();
        graphics.text(font, price, (getWidth() - font.width(price)) / 2, 33, 0xFF8B1A1A, false);
    }
}
