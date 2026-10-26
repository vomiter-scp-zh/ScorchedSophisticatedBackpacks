package com.vomiter.scorchedbackpacks;

import com.vomiter.scorchedbackpacks.upgrade.AmmoUpgradeContainer;
import com.vomiter.scorchedbackpacks.upgrade.AmmoUpgradeItem;
import com.vomiter.scorchedbackpacks.upgrade.AmmoUpgradeWrapper;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import net.minecraftforge.registries.DeferredRegister;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.registries.RegistryObject;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerRegistry;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;

@Mod(ScorchedBackpacks.MOD_ID)
public class ScorchedBackpacks {
    public static final String MOD_ID = "scorched_sophisticated_backpacks";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<AmmoUpgradeItem> AMMO_UPGRADE = ITEMS.register("ammo_manufacturing_upgrade", AmmoUpgradeItem::new);
    public static final UpgradeContainerType<AmmoUpgradeWrapper, AmmoUpgradeContainer> AMMO_CONTAINER =
            new UpgradeContainerType<>(AmmoUpgradeContainer::new);

    public ScorchedBackpacks() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(this::creativeContents);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        MinecraftForge.EVENT_BUS.addListener(ExoSuitBatteryHandler::onPlayerTick);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> UpgradeContainerRegistry.register(AMMO_UPGRADE.getId(), AMMO_CONTAINER));
    }

    private void creativeContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.TOOLS_AND_UTILITIES) {
            event.accept(AMMO_UPGRADE);
        }
    }
}
