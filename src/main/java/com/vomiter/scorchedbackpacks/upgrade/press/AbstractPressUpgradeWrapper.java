package com.vomiter.scorchedbackpacks.upgrade.press;

import com.vomiter.scorchedbackpacks.upgrade.macerator.AbstractMaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeItem;
import com.vomiter.scorchedbackpacks.upgrade.processing.ProcessingUpgradeWrapper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;

import java.util.function.Consumer;

public abstract class AbstractPressUpgradeWrapper <R extends Recipe<RIN>, RIN extends RecipeInput> extends ProcessingUpgradeWrapper<AbstractPressUpgradeWrapper<?, ?>, PressUpgradeItem, R, RIN> {
    protected AbstractPressUpgradeWrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
        super(storage, upgrade, saveHandler);
    }
}
