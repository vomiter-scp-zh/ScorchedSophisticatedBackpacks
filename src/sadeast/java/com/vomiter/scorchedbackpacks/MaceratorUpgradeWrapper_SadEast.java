package com.vomiter.scorchedbackpacks;

import com.vomiter.scorchedbackpacks.upgrade.macerator.AbstractMaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import top.ribs.scguns.client.screen.MaceratorRecipe;

import java.util.Optional;
import java.util.function.Consumer;

public class MaceratorUpgradeWrapper_SadEast extends AbstractMaceratorUpgradeWrapper<MaceratorRecipe, MaceratorRecipe.Input> {
    protected MaceratorUpgradeWrapper_SadEast(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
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
        return 100;
    }

    @Override
    protected Optional<MachineCrafting.CraftingPlan> findCraftingPlan(MaceratorRecipe recipe, Level level) {
        if (recipe.getIngredients().size() > 4) {
            return Optional.empty();
        }
        MachineCrafting.Assemble assemble = (ingredients) -> {
            return recipe.assemble(new MaceratorRecipe.Input(ingredients), level.registryAccess());
        };

        return MachineCrafting.findCraftingPlan(storageWrapper.getInventoryHandler(),
                recipe.getIngredients(), assemble);
    }
}
