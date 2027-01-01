package com.vomiter.scorchedbackpacks;

import com.vomiter.scorchedbackpacks.compat.ISCGVersionHandler;
import com.vomiter.scorchedbackpacks.mixin.elmo.exosuit.ExoSuitDataMixin;
import com.vomiter.scorchedbackpacks.upgrade.macerator.AbstractMaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.AbstractPressUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeWrapper;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;

public class ELMOVersionHandler implements ISCGVersionHandler {

    static UpgradeType<AbstractPressUpgradeWrapper<?, ?>> PRESS_TYPE = null;
    static UpgradeType<AbstractMaceratorUpgradeWrapper<?, ?>> MACERATOR_TYPE = null;

    @Override
    public UpgradeType<AbstractPressUpgradeWrapper<?, ?>> getPressType() {
        if (PRESS_TYPE == null) PRESS_TYPE = new UpgradeType<>(PressUpgradeWrapper::new);
        return PRESS_TYPE;
    }

    @Override
    public UpgradeType<AbstractMaceratorUpgradeWrapper<?, ?>> getMaceratorType() {
        if (MACERATOR_TYPE == null) MACERATOR_TYPE = new UpgradeType<>(MaceratorUpgradeWrapper::new);
        return MACERATOR_TYPE;
    }

    @Override
    public void postCharge(ItemStack chestPiece) {
        ISCGVersionHandler.super.postCharge(chestPiece);
        var map = ExoSuitDataMixin.getSlotCache();
        map.remove(System.identityHashCode(chestPiece));
    }
}
