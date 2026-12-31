package com.vomiter.scorchedbackpacks.client;

import com.vomiter.scorchedbackpacks.ScorchedBackpacks;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeGuiManager;

@EventBusSubscriber(modid = ScorchedBackpacks.MOD_ID, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            UpgradeGuiManager.registerTab(ScorchedBackpacks.PRESS_CONTAINER, PressUpgradeTab::new);
            UpgradeGuiManager.registerTab(ScorchedBackpacks.MACERATOR_CONTAINER, MaceratorUpgradeTab::new);
        });
    }
}
