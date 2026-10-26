package com.vomiter.scorchedbackpacks.upgrade;

import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.List;

public class AmmoUpgradeItem extends UpgradeItemBase<AmmoUpgradeWrapper> {
    private static final UpgradeType<AmmoUpgradeWrapper> TYPE = new UpgradeType<>(AmmoUpgradeWrapper::new);

    public AmmoUpgradeItem() {
        super(Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<AmmoUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of();
    }
}
