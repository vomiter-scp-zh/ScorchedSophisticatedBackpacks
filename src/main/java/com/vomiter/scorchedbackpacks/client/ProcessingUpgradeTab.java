package com.vomiter.scorchedbackpacks.client;

import com.vomiter.scorchedbackpacks.upgrade.processing.ProcessingUpgradeContainer;
import net.minecraft.network.chat.Component;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.inventory.Slot;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.CompositeWidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.controls.WidgetBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Dimension;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.GuiHelper;
import com.vomiter.scorchedbackpacks.upgrade.processing.ProcessingUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicControl;

public abstract class ProcessingUpgradeTab<W extends ProcessingUpgradeWrapper<W, ?, ?, ?>,
        C extends ProcessingUpgradeContainer<W, C>> extends UpgradeSettingsTab<C> {
    private final FilterLogicControl.Basic filter;
    private final FuelControl fuel;

    protected ProcessingUpgradeTab(C container, Position position, StorageScreenBase<?> screen, String translationKey) {
        super(container, position, screen, Component.translatable(translationKey),
                Component.translatable(translationKey + ".tooltip"));
        filter = addHideableChild(new FilterLogicControl.Basic(screen, new Position(x + 3, y + 24), container.getFilter(), 3));
        fuel = addHideableChild(new FuelControl(new Position(x + 3, filter.getY() + filter.getHeight() + 4), container));
    }

    @Override
    protected void moveSlotsToTab() {
        filter.moveSlotsToView();
        Slot slot = getContainer().getFuelSlot();
        slot.x = fuel.getX() + 1 - screen.getGuiLeft();
        slot.y = fuel.getY() + 17 - screen.getGuiTop();
        Slot previewSlot = getContainer().getPreviewSlot();
        previewSlot.x = fuel.getX() + 1 - screen.getGuiLeft() + 32;
        previewSlot.y = fuel.getY() + 17 - screen.getGuiTop();
    }

    private static class FuelControl extends CompositeWidgetBase<WidgetBase> {
        private static final ResourceLocation PRESS_TEXTURE = ResourceLocation.fromNamespaceAndPath("scguns", "textures/gui/mechanical_press_gui.png");
        private static final ResourceLocation BATTERY_EMPTY_TEXTURE = ResourceLocation.fromNamespaceAndPath(
                "scorched_sophisticated_backpacks", "textures/gui/battery_empty.png");
        private static final ResourceLocation BATTERY_FULL_TEXTURE = ResourceLocation.fromNamespaceAndPath(
                "scorched_sophisticated_backpacks", "textures/gui/battery_full.png");
        private static final int BATTERY_WIDTH = 16;
        private static final int BATTERY_HEIGHT = 12;
        private final ProcessingUpgradeContainer<?, ?> container;

        private FuelControl(Position position, ProcessingUpgradeContainer<?, ?> container) {
            super(position, new Dimension(54, 36));
            this.container = container;
        }

        @Override
        protected void renderBg(GuiGraphics graphics, Minecraft minecraft, int mouseX, int mouseY) {
            GuiHelper.renderSlotsBackground(graphics, x, y + 16, 1, 1);
            GuiHelper.renderSlotsBackground(graphics, x + 32, y + 16, 1, 1);

            ProcessingUpgradeWrapper<?, ?, ?, ?> wrapper = container.getUpgradeWrapper();
            if (wrapper.getBurnTime() <= 0 && wrapper.getBatteryEnergyStored() > 0) {
                int batteryX = x + 1;
                graphics.blit(BATTERY_EMPTY_TEXTURE, batteryX, y, 0, 0,
                        BATTERY_WIDTH, BATTERY_HEIGHT, BATTERY_WIDTH, BATTERY_HEIGHT);
                int height = (int) (wrapper.getBatteryEnergyStored() * BATTERY_HEIGHT / wrapper.getBatteryCapacity());
                if (height > 0) {
                    int top = BATTERY_HEIGHT - height;
                    graphics.blit(BATTERY_FULL_TEXTURE, batteryX, y + top, 0, top,
                            BATTERY_WIDTH, height, BATTERY_WIDTH, BATTERY_HEIGHT);
                }
            } else {
                // Original flame when burning fuel, or when there is no stored battery energy.
                graphics.blit(PRESS_TEXTURE, x + 2, y, 86, 46, 14, 13);
                if (wrapper.getBurnTime() > 0) {
                    int height = Math.min(12,
                            wrapper.getBurnTime() * 12 / Math.max(1, wrapper.getMaxBurnTime()));
                    graphics.blit(PRESS_TEXTURE, x + 2, y + 12 - height, 176, 12 - height, 14, height + 1);
                }
            }

            // below preview slot。
            int barX = x + 32;
            int barY = y + 35;
            int barWidth = 18;
            int barHeight = 1;

            graphics.fill(
                    barX, barY,
                    barX + barWidth, barY + barHeight,
                    0xFF373737
            );

            int total = wrapper.getProcessingTime();
            if (total > 0) {
                int filledWidth = (int) Math.min(
                        barWidth,
                        (long) wrapper.getProgress() * barWidth / total
                );

                graphics.fill(
                        barX, barY,
                        barX + filledWidth, barY + barHeight,
                        0xFFFFB347
                );
            }
        }

        @Override
        public void updateNarration(NarrationElementOutput output) {
        }
    }
}
