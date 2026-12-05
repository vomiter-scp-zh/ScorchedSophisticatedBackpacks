package com.vomiter.scorchedbackpacks.client;

import com.vomiter.scorchedbackpacks.ScorchedBackpacks;
import net.minecraftforge.api.distmarker.Dist;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLClientSetupEvent;
import net.p3pp3rf1y.sophisticatedcore.client.gui.UpgradeGuiManager;

@Mod.EventBusSubscriber(modid = ScorchedBackpacks.MOD_ID, bus = Mod.EventBusSubscriber.Bus.MOD, value = Dist.CLIENT)
public final class ClientSetup {
    private ClientSetup() {}

    @SubscribeEvent
    public static void setup(FMLClientSetupEvent event) {
        event.enqueueWork(() -> {
            UpgradeGuiManager.registerTab(ScorchedBackpacks.AMMO_CONTAINER, PressUpgradeTab::new);
            UpgradeGuiManager.registerTab(ScorchedBackpacks.MACERATOR_CONTAINER, MaceratorUpgradeTab::new);
        });
    }
}
