package com.vomiter.scorchedbackpacks;

import com.vomiter.scorchedbackpacks.compat.ISCGVersionHandler;
import com.vomiter.scorchedbackpacks.upgrade.macerator.AbstractMaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.AbstractPressUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

public class SadEastVersionHandler implements ISCGVersionHandler {
    @Override
    public boolean shouldApplyMixin(String mixinClassName) {
        return mixinClassName.contains("sadeast");
    }

    @Override
    public UpgradeType<AbstractPressUpgradeWrapper<?, ?>> getPressType() {
        return new UpgradeType<>(PressUpgradeWrapper_SadEast::new);
    }

    @Override
    public UpgradeType<AbstractMaceratorUpgradeWrapper<?, ?>> getMaceratorType() {
        return new UpgradeType<>(MaceratorUpgradeWrapper_SadEast::new);
    }
}
