package com.vomiter.scorchedbackpacks.upgrade.press;

import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting;
import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting.CraftingPlan;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.inventory.InventoryHandler;
import top.ribs.scguns.client.screen.MechanicalPressRecipe;

import java.util.Optional;

public final class PressCrafting {
    private PressCrafting() {}

    public static boolean craft(InventoryHandler inventory, MechanicalPressRecipe recipe, Level level) {
        return findCraftingPlan(inventory, recipe, level)
                .map(plan -> MachineCrafting.craft(inventory, plan, level)).orElse(false);
    }

    public static Optional<CraftingPlan> findCraftingPlan(InventoryHandler inventory,
                                                         MechanicalPressRecipe recipe, Level level) {
        if (recipe.getIngredients().size() > 3) {
            return Optional.empty();
        }
        return MachineCrafting.findCraftingPlan(inventory, recipe.getIngredients(),
                recipe.getResultItem(level.registryAccess()),
                recipe.requiresMold() ? recipe.getMoldItem() : Ingredient.EMPTY);
    }
}
