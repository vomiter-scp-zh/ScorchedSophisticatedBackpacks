package com.vomiter.scorchedbackpacks.upgrade.macerator;

import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.List;

public class MaceratorUpgradeItem extends UpgradeItemBase<MaceratorUpgradeWrapper> {
    private static final UpgradeType<MaceratorUpgradeWrapper> TYPE = new UpgradeType<>(MaceratorUpgradeWrapper::new);

    public MaceratorUpgradeItem() {
        super(Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<MaceratorUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of();
    }
}
