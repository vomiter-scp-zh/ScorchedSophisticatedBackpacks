package com.vomiter.scorchedbackpacks.upgrade.press;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SlotSuppliedHandler;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicContainer;
import org.jetbrains.annotations.NotNull;

public class PressUpgradeContainer extends UpgradeContainerBase<PressUpgradeWrapper, PressUpgradeContainer> {
    private final FilterLogicContainer<FilterLogic> filter;
    private final Slot fuelSlot;
    private final Slot previewSlot;

    public PressUpgradeContainer(Player player, int id, PressUpgradeWrapper wrapper, UpgradeContainerType<PressUpgradeWrapper, PressUpgradeContainer> type) {
        super(player, id, wrapper, type);
        filter = new FilterLogicContainer<>(supplyFromWrapper(PressUpgradeWrapper::getFilterLogic), this, slots::add);
        fuelSlot = new SlotSuppliedHandler(supplyFromWrapper(PressUpgradeWrapper::getFuelInventory), 0, -100, -100);
        previewSlot = new SlotSuppliedHandler(supplyFromWrapper(PressUpgradeWrapper::getPreviewStack), 0, -100, -100){
            @Override
            public boolean mayPlace(@NotNull ItemStack stack) {
                return false;
            }

            @Override
            public boolean mayPickup(Player player) {
                return false;
            }
        };
        slots.add(fuelSlot);
        slots.add(previewSlot);
    }

    public Slot getFuelSlot() {
        return fuelSlot;
    }

    public FilterLogicContainer<FilterLogic> getFilter() {
        return filter;
    }

    @Override
    public void handleMessage(CompoundTag data) {
        filter.handleMessage(data);
    }

    public Slot getPreviewSlot() {
        return previewSlot;
    }
}
