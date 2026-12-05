package com.vomiter.scorchedbackpacks.upgrade.macerator;

import net.p3pp3rf1y.sophisticatedcore.upgrades.IUpgradeCountLimitConfig;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import org.jetbrains.annotations.NotNull;

import java.util.List;

public class MaceratorUpgradeItem extends UpgradeItemBase<MaceratorUpgradeWrapper> {
    private static final UpgradeType<MaceratorUpgradeWrapper> TYPE = new UpgradeType<>(MaceratorUpgradeWrapper::new);

    protected MaceratorUpgradeItem(IUpgradeCountLimitConfig upgradeTypeLimitConfig) {
        super(upgradeTypeLimitConfig);
    }

    @Override
    public @NotNull UpgradeType<MaceratorUpgradeWrapper> getType() {
        return TYPE;
    }

    @Override
    public @NotNull List<UpgradeConflictDefinition> getUpgradeConflicts() {
        return List.of();
    }
}
