package com.vomiter.scorchedbackpacks.upgrade.macerator;

import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting;
import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting.CraftingPlan;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import top.ribs.scguns.client.screen.MaceratorRecipe;
import top.ribs.scguns.common.recipe.ContainerRecipeInput;

import java.util.Optional;
import java.util.function.Consumer;

public class MaceratorUpgradeWrapper extends AbstractMaceratorUpgradeWrapper<MaceratorRecipe, ContainerRecipeInput> {
    public MaceratorUpgradeWrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
        super(storage, upgrade, saveHandler);
    }

    @Override
    protected RecipeType<MaceratorRecipe> getRecipeType() {
        return MaceratorRecipe.Type.INSTANCE;
    }

    @Override
    protected Class<MaceratorRecipe> getRecipeClass() {
        return MaceratorRecipe.class;
    }

    @Override
    protected int getProcessingTime(MaceratorRecipe recipe) {
        // SCG 0.5.5 fuel and powered macerators both use a fixed maxProgress of 100.
        return 100;
    }

    @Override
    protected Optional<CraftingPlan> findCraftingPlan(MaceratorRecipe recipe, Level level) {
        if (recipe.getIngredients().size() > 4) {
            return Optional.empty();
        }
        MachineCrafting.Assemble assemble = (ingredients, reservedTool) -> {
            var container = new SimpleContainer(4);
            for (int ingredientIndex = 0; ingredientIndex < ingredients.size(); ingredientIndex++) {
                container.setItem(ingredientIndex, ingredients.get(ingredientIndex));
            }
            var containerRecipeInput = new ContainerRecipeInput(container);
            return recipe.assemble(containerRecipeInput, level.registryAccess());
        };

        return MachineCrafting.findCraftingPlan(
                storageWrapper.getInventoryHandler(),
                recipe.getIngredients(),
                assemble);
    }
}
