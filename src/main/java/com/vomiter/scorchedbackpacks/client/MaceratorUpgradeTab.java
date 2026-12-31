package com.vomiter.scorchedbackpacks.client;

import com.vomiter.scorchedbackpacks.upgrade.macerator.AbstractMaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeContainer;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

public class MaceratorUpgradeTab extends ProcessingUpgradeTab<AbstractMaceratorUpgradeWrapper<?, ?>, MaceratorUpgradeContainer> {
    public MaceratorUpgradeTab(MaceratorUpgradeContainer container, Position position, StorageScreenBase<?> screen) {
        super(container, position, screen, "gui.scorched_sophisticated_backpacks.macerator");
    }
}
