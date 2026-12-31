package com.vomiter.scorchedbackpacks.upgrade.macerator;

import com.vomiter.scorchedbackpacks.compat.ISCGVersionHandler;
import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.List;

public class MaceratorUpgradeItem extends UpgradeItemBase<AbstractMaceratorUpgradeWrapper<?, ?>> {

    public MaceratorUpgradeItem() {
        super(Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<AbstractMaceratorUpgradeWrapper<?, ?>> getType() {
        return ISCGVersionHandler.get().getMaceratorType();
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of();
    }
}
