package com.vomiter.scorchedbackpacks.upgrade.macerator;

import com.vomiter.scorchedbackpacks.upgrade.processing.ProcessingUpgradeContainer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;

public class MaceratorUpgradeContainer extends ProcessingUpgradeContainer<AbstractMaceratorUpgradeWrapper<?, ?>, MaceratorUpgradeContainer> {
    public MaceratorUpgradeContainer(Player player, int id, AbstractMaceratorUpgradeWrapper wrapper,
                                 UpgradeContainerType<AbstractMaceratorUpgradeWrapper<?, ?>, MaceratorUpgradeContainer> type) {
        super(player, id, wrapper, type);
    }
}
