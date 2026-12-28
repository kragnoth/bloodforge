package com.kragnoth.bloodforge.client.jei;

import com.kragnoth.bloodforge.Bloodforge;
import com.kragnoth.bloodforge.config.Feature;
import com.kragnoth.bloodforge.line.StepKind;
import com.kragnoth.bloodforge.line.StepRecipe;
import com.simibubi.create.foundation.recipe.CreateRecipeAccess;
import com.titammods.compat.jei.TitamModsJEIPlugin;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.recipe.types.IRecipeHolderType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.gui.builder.IIngredientAcceptor;
import mezz.jei.api.recipe.category.extensions.vanilla.smithing.ISmithingCategoryExtension;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.IVanillaCategoryExtensionRegistration;
import com.kragnoth.bloodforge.metal.PlatingRecipe;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.core.registries.BuiltInRegistries;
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
        info(registration, Feature.BURNER_BLAZE, "burner_blaze", "hephaestus:molten_blaze_bucket", "create:blaze_burner");
        info(registration, Feature.PURIFYING_PIPE, "purifying_pipe", "thaumaturge:purifying_bucket");
        info(registration, Feature.ICHOR, "ichor", "bloodforge:ichor_bucket");
        info(registration, Feature.BLOOD_QUENCHING, "blood_quenching", "create:spout");
        info(registration, Feature.SANGUINE_INFUSION, "sanguine_infusion", "thaumaturge:infusion_matrix", "neovitae:ara_vitae");
        info(registration, Feature.CONFESSION_CIRCLE, "confession_circle", "neovitae:spiritus_gem_petty", "neovitae:arcane_scribe_tool");
        info(registration, Feature.EMPTY_SUIT, "empty_suit", "neovitae:raw_crystal_shard", "neovitae:spiritus_ruina_shard", "neovitae:spiritus_nihilum_shard", "neovitae:spiritus_invictus_shard", "neovitae:spiritus_vindicta_shard");
        info(registration, Feature.TAINTED_LOAM, "tainted_loam", "bloodforge:tainted_loam");
        info(registration, Feature.DEMON_LOAM, "demon_loam", "bloodforge:demon_loam");
        info(registration, Feature.BLOOD_ARBOR, "blood_arbor", "bloodforge:blood_arbor");
        info(registration, Feature.AURA_CROPS, "aura_petal", "bloodforge:aura_petal");
        info(registration, Feature.RITUAL_GEARS, "ritual_gears", "lineshaft:glyph_ring", "neovitae:master_ritual_stone");
        info(registration, Feature.VOTIVE_INFUSION, "votive_infusion", "tarbound:votive_skull", "tarbound:votive_rack");
        info(registration, Feature.TOLLING_HOUR, "tolling_hour", "create:peculiar_bell", "neovitae:master_ritual_stone");
        info(registration, Feature.ELDRITCH_WING, "eldritch_wing", "bloodforge:eldritch_key");
    }

    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        if (ModList.get().isLoaded("create")) Steps.stations(registration);
        if (Feature.SPOUT_CASTING.on()) Casting.stations(registration);
    }

    @Override
    public void registerVanillaCategoryExtensions(IVanillaCategoryExtensionRegistration registration) {
        if (Feature.SUIT_PLATING.available()) registration.getSmithingCategory().addExtension(PlatingRecipe.class, new Plating());
    }

    private static void info(IRecipeRegistration registration, Feature feature, String key, String... items) {
        if (!feature.on()) return;
        for (String id : items) {
            BuiltInRegistries.ITEM.getOptional(Identifier.parse(id)).ifPresent(item -> registration.addIngredientInfo(item, Component.translatable("jei.bloodforge." + key)));
        }
    }

    private static final class Plating implements ISmithingCategoryExtension<PlatingRecipe> {
        @Override
        public <T extends IIngredientAcceptor<T>> void setTemplate(PlatingRecipe recipe, T slot) {
            recipe.templateIngredient().ifPresent(slot::add);
        }

        @Override
        public <T extends IIngredientAcceptor<T>> void setBase(PlatingRecipe recipe, T slot) {
            slot.add(recipe.baseIngredient());
        }

        @Override
        public <T extends IIngredientAcceptor<T>> void setAddition(PlatingRecipe recipe, T slot) {
            recipe.additionIngredient().ifPresent(slot::add);
        }

        @Override
        public <T extends IIngredientAcceptor<T>> void setOutput(PlatingRecipe recipe, T slot) {
            recipe.baseIngredient().items().forEach(suit -> slot.add(recipe.plated(new ItemStack(suit))));
        }
    }

    private static final class Casting {
        static void stations(IRecipeCatalystRegistration registration) {
            var spout = BuiltInRegistries.ITEM.getValue(Identifier.fromNamespaceAndPath("create", "spout"));
            registration.addCraftingStation(TitamModsJEIPlugin.CASTING_TABLE_TYPE, spout);
            registration.addCraftingStation(TitamModsJEIPlugin.CASTING_BASIN_TYPE, spout);
        }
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
