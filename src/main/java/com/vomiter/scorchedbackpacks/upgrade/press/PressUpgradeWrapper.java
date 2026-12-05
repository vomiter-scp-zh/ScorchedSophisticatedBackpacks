package com.vomiter.scorchedbackpacks.upgrade.press;

import com.vomiter.scorchedbackpacks.upgrade.processing.ProcessingUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting.CraftingPlan;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import top.ribs.scguns.client.screen.MechanicalPressRecipe;

import java.util.Optional;
import java.util.function.Consumer;

public class PressUpgradeWrapper extends ProcessingUpgradeWrapper<PressUpgradeWrapper, PressUpgradeItem, MechanicalPressRecipe> {
    public PressUpgradeWrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
        super(storage, upgrade, saveHandler, "scorchedPress");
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
        return PressCrafting.findCraftingPlan(storageWrapper.getInventoryHandler(), recipe, level);
    }
}
