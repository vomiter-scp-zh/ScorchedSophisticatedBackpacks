package com.vomiter.scorchedbackpacks.upgrade.macerator;

import com.vomiter.scorchedbackpacks.upgrade.processing.ProcessingUpgradeContainer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;

public class MaceratorUpgradeContainer extends ProcessingUpgradeContainer<MaceratorUpgradeWrapper, MaceratorUpgradeContainer> {
    public MaceratorUpgradeContainer(Player player, int id, MaceratorUpgradeWrapper wrapper,
                                 UpgradeContainerType<MaceratorUpgradeWrapper, MaceratorUpgradeContainer> type) {
        super(player, id, wrapper, type);
    }
}
