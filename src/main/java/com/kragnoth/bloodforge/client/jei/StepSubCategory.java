package com.kragnoth.bloodforge.client.jei;

import com.kragnoth.bloodforge.line.StepRecipe;
import com.simibubi.create.compat.jei.category.sequencedAssembly.SequencedAssemblySubCategory;
import com.simibubi.create.content.processing.sequenced.SequencedRecipe;
import net.minecraft.client.gui.GuiGraphics;

/** The step's block, in Create's page for a sequenced assembly. */
public final class StepSubCategory extends SequencedAssemblySubCategory {
    public StepSubCategory() {
        super(25);
    }

    @Override
    public void draw(SequencedRecipe<?> step, GuiGraphics graphics, double mouseX, double mouseY, int index) {
        if (step.getRecipe() instanceof StepRecipe recipe) graphics.renderItem(StepCategory.station(recipe.kind()), (getWidth() - 16) / 2, 50);
    }
}
