package com.kragnoth.bloodforge.line;

import com.simibubi.create.content.processing.recipe.ProcessingRecipe;
import com.simibubi.create.content.processing.sequenced.IAssemblyRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.Map;

/** An item on a belt or depot is worked by a chalk circle, Hellfire Forge or pedestal. Works alone or in a sequenced assembly. */
public class StepRecipe extends ProcessingRecipe<SingleRecipeInput, StepParams> implements IAssemblyRecipe {
    private final StepKind kind;

    public StepRecipe(StepKind kind, StepParams params) {
        super(kind, params);
        this.kind = kind;
    }

    public StepKind kind() {
        return kind;
    }

    public Map<Identifier, Integer> price() {
        return params.price;
    }

    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return !input.isEmpty() && ingredients.getFirst().test(input.getItem(0));
    }

    @Override
    protected int getMaxInputCount() {
        return 1;
    }

    @Override
    protected int getMaxOutputCount() {
        return 4;
    }

    @Override
    public void addAssemblyIngredients(List<Ingredient> list) {}

    @Override
    public Component getDescriptionForAssembly() {
        return Component.translatable("bloodforge.step." + kind.getId().getPath(), priceText());
    }

    public Component priceText() {
        MutableComponent text = Component.empty();
        price().entrySet().stream().sorted(Map.Entry.comparingByKey()).forEach(entry -> {
            if (!text.getSiblings().isEmpty()) text.append(", ");
            text.append(String.format("%,d ", entry.getValue())).append(name(entry.getKey()));
        });
        return text;
    }

    private Component name(Identifier id) {
        return Component.translatable(kind == StepKind.PEDESTAL ? id.toLanguageKey("aspect") : "bloodforge.price." + id.getPath());
    }
}
