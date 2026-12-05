package com.vomiter.scorchedbackpacks.upgrade.press;

import com.vomiter.scorchedbackpacks.upgrade.processing.ProcessingUpgradeContainer;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;

public class PressUpgradeContainer extends ProcessingUpgradeContainer<PressUpgradeWrapper, PressUpgradeContainer> {
    public PressUpgradeContainer(Player player, int id, PressUpgradeWrapper wrapper,
                                 UpgradeContainerType<PressUpgradeWrapper, PressUpgradeContainer> type) {
        super(player, id, wrapper, type);
    }
}
