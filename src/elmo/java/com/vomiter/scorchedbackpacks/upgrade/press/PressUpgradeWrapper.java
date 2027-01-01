package com.vomiter.scorchedbackpacks.upgrade.press;

import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting;
import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting.CraftingPlan;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import top.ribs.scguns.client.screen.MechanicalPressRecipe;
import top.ribs.scguns.common.recipe.ContainerRecipeInput;

import java.util.Optional;
import java.util.function.Consumer;

public class PressUpgradeWrapper extends AbstractPressUpgradeWrapper<MechanicalPressRecipe, ContainerRecipeInput> {
    public PressUpgradeWrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
        super(storage, upgrade, saveHandler);
    }

    @Override
    protected RecipeType<MechanicalPressRecipe> getRecipeType() {
        return MechanicalPressRecipe.Type.INSTANCE;
    }

    @Override
    protected Class<MechanicalPressRecipe> getRecipeClass() {
        return MechanicalPressRecipe.class;
    }

    @Override
    protected int getProcessingTime(MechanicalPressRecipe recipe) {
        return recipe.getProcessingTime();
    }

    @Override
    protected Optional<CraftingPlan> findCraftingPlan(MechanicalPressRecipe recipe, Level level) {
        if (recipe.getIngredients().size() > 3) {
            return Optional.empty();
        }
        MachineCrafting.Assemble assemble = (ingredients, reservedTool) -> {
            var container = new SimpleContainer(4);
            for (int ingredientIndex = 0; ingredientIndex < ingredients.size(); ingredientIndex++) {
                container.setItem(ingredientIndex, ingredients.get(ingredientIndex));
            }
            container.setItem(3, reservedTool);
            var containerRecipeInput = new ContainerRecipeInput(container);
            return recipe.assemble(containerRecipeInput, level.registryAccess());
        };

        return MachineCrafting.findCraftingPlan(storageWrapper.getInventoryHandler(), recipe.getIngredients(),
                assemble,
                recipe.requiresMold() ? recipe.getMoldItem() : Ingredient.EMPTY);
    }
}
