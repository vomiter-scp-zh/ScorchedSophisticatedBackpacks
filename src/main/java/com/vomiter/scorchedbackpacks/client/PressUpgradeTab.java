package com.vomiter.scorchedbackpacks.client;

import com.vomiter.scorchedbackpacks.upgrade.PressUpgradeContainer;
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
import com.vomiter.scorchedbackpacks.upgrade.PressUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.client.gui.StorageScreenBase;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeSettingsTab;
import net.p3pp3rf1y.sophisticatedcore.client.gui.utils.Position;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogicControl;

public class PressUpgradeTab extends UpgradeSettingsTab<PressUpgradeContainer> {
    private final FilterLogicControl.Basic filter;
    private final FuelControl fuel;

    public PressUpgradeTab(PressUpgradeContainer container, Position position, StorageScreenBase<?> screen) {
        super(container, position, screen, Component.translatable("gui.scorched_sophisticated_backpacks.press"),
                Component.translatable("gui.scorched_sophisticated_backpacks.press.tooltip"));
        filter = addHideableChild(new FilterLogicControl.Basic(screen, new Position(x + 3, y + 24), container.getFilter(), 3));
        fuel = addHideableChild(new FuelControl(new Position(x + 3, filter.getY() + filter.getHeight() + 4), container));
    }

    @Override
    protected void moveSlotsToTab() {
        filter.moveSlotsToView();
        Slot slot = getContainer().getFuelSlot();
        slot.x = fuel.getX() + 1 - screen.getGuiLeft();
        slot.y = fuel.getY() + 17 - screen.getGuiTop();
    }

    private static class FuelControl extends CompositeWidgetBase<WidgetBase> {
        private static final ResourceLocation PRESS_TEXTURE = new ResourceLocation("scguns", "textures/gui/mechanical_press_gui.png");
        private final PressUpgradeContainer container;

        private FuelControl(Position position, PressUpgradeContainer container) {
            super(position, new Dimension(54, 34));
            this.container = container;
        }

        @Override
        protected void renderBg(GuiGraphics graphics, Minecraft minecraft, int mouseX, int mouseY) {
            GuiHelper.renderSlotsBackground(graphics, x, y + 16, 1, 1);
            // Unlit flame and fuel slot use the original press atlas (256 x 256).
            graphics.blit(PRESS_TEXTURE, x + 2, y, 86, 46, 14, 13);
            PressUpgradeWrapper wrapper = container.getUpgradeWrapper();
            if (wrapper.getBurnTime() > 0 || wrapper.isPowered()) {
                int height = wrapper.isPowered() ? 12 : Math.min(12,
                        wrapper.getBurnTime() * 12 / Math.max(1, wrapper.getMaxBurnTime()));
                graphics.blit(PRESS_TEXTURE, x + 2, y + 12 - height, 176, 12 - height, 14, height + 1);
            }
            if (wrapper.isPowered()) {
                graphics.drawString(minecraft.font, "FE", x + 22, y + 3, 0x55FFFF, false);
            }
        }

        @Override
        public void updateNarration(NarrationElementOutput output) {
        }
    }
}
