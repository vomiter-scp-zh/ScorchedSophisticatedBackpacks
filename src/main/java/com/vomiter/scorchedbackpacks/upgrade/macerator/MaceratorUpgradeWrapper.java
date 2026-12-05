package com.vomiter.scorchedbackpacks.upgrade.macerator;

import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;

import java.util.function.Consumer;

public class MaceratorUpgradeWrapper extends UpgradeWrapperBase<MaceratorUpgradeWrapper, MaceratorUpgradeItem> implements ITickableUpgrade {
    protected MaceratorUpgradeWrapper(IStorageWrapper storageWrapper, ItemStack upgrade, Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }
}
