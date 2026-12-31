package com.vomiter.scorchedbackpacks.client;

import com.vomiter.scorchedbackpacks.upgrade.press.AbstractPressUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeContainer;
import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;

public class PressUpgradeTab extends ProcessingUpgradeTab<AbstractPressUpgradeWrapper<?, ?>, PressUpgradeContainer> {
    public PressUpgradeTab(PressUpgradeContainer container, Position position, StorageScreenBase<?> screen) {
        super(container, position, screen, "gui.scorched_sophisticated_backpacks.press");
    }
}
