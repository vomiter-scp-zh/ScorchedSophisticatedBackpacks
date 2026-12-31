package com.vomiter.scorchedbackpacks.upgrade.macerator;

import com.vomiter.scorchedbackpacks.upgrade.processing.ProcessingUpgradeWrapper;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeInput;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;

import java.util.function.Consumer;

public abstract class AbstractMaceratorUpgradeWrapper <R extends Recipe<RIN>, RIN extends RecipeInput> extends ProcessingUpgradeWrapper<AbstractMaceratorUpgradeWrapper<?, ?>, MaceratorUpgradeItem, R, RIN> {
    protected AbstractMaceratorUpgradeWrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
        super(storage, upgrade, saveHandler);
    }
}
