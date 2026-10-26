package com.vomiter.scorchedbackpacks.client;

import com.vomiter.scorchedbackpacks.upgrade.AmmoUpgradeContainer;
import net.minecraft.network.chat.Component;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicControl;

public class AmmoUpgradeTab extends UpgradeSettingsTab<AmmoUpgradeContainer> {
    private final FilterLogicControl.Basic filter;

    public AmmoUpgradeTab(AmmoUpgradeContainer container, Position position, StorageScreenBase<?> screen) {
        super(container, position, screen, Component.translatable("gui.scorched_sophisticated_backpacks.ammo"),
                Component.translatable("gui.scorched_sophisticated_backpacks.ammo.tooltip"));
        filter = addHideableChild(new FilterLogicControl.Basic(screen, new Position(x + 3, y + 24), container.getFilter(), 3));
    }

    @Override
    protected void moveSlotsToTab() {
        filter.moveSlotsToView();
    }
}
