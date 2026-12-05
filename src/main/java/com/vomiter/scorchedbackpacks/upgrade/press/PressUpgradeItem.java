package com.vomiter.scorchedbackpacks.upgrade.press;

import net.p3pp3rf1y.sophisticatedbackpacks.Config;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

import java.util.List;

public class PressUpgradeItem extends UpgradeItemBase<PressUpgradeWrapper> {
    private static final UpgradeType<PressUpgradeWrapper> TYPE = new UpgradeType<>(PressUpgradeWrapper::new);

    public PressUpgradeItem() {
        super(Config.SERVER.maxUpgradesPerStorage);
    }

    @Override
    public UpgradeType<PressUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of();
    }
}
