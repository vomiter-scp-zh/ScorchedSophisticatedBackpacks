package com.vomiter.scorchedbackpacks.upgrade.processing;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.p3pp3rf1y.sophisticatedcore.common.gui.SlotSuppliedHandler;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerBase;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicContainer;
import org.jetbrains.annotations.NotNull;

public abstract class ProcessingUpgradeContainer<W extends ProcessingUpgradeWrapper<W, ?, ?, ?>,
        C extends ProcessingUpgradeContainer<W, C>> extends UpgradeContainerBase<W, C> {
    private final FilterLogicContainer<FilterLogic> filter;
    private final Slot fuelSlot;
    private final Slot previewSlot;

    protected ProcessingUpgradeContainer(Player player, int id, W wrapper, UpgradeContainerType<W, C> type) {
        super(player, id, wrapper, type);
        filter = new FilterLogicContainer<>(supplyFromWrapper(ProcessingUpgradeWrapper::getFilterLogic), this, slots::add);
        fuelSlot = new SlotSuppliedHandler(supplyFromWrapper(ProcessingUpgradeWrapper::getFuelInventory), 0, -100, -100){
            @Override
            public boolean mayPlace(ItemStack stack) {
                return super.mayPlace(stack) && stack.getBurnTime(RecipeType.SMELTING) > 0;
            }
        };
        previewSlot = new SlotSuppliedHandler(supplyFromWrapper(ProcessingUpgradeWrapper::getPreviewStack), 0, -100, -100){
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
    public void handlePacket(CompoundTag data) {
        filter.handlePacket(data);
    }

    public Slot getPreviewSlot() {
        return previewSlot;
    }
}
