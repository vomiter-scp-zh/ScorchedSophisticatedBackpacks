package com.vomiter.scorchedbackpacks;

import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeContainer;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeContainer;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeItem;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeItem;
import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeWrapper;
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
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerRegistry;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;

@Mod(ScorchedBackpacks.MOD_ID)
public class ScorchedBackpacks {
    public static final String MOD_ID = "scorched_sophisticated_backpacks";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(ForgeRegistries.ITEMS, MOD_ID);
    public static final RegistryObject<PressUpgradeItem> AMMO_UPGRADE = ITEMS.register("press_upgrade", PressUpgradeItem::new);
    public static final UpgradeContainerType<PressUpgradeWrapper, PressUpgradeContainer> AMMO_CONTAINER =
            new UpgradeContainerType<>(PressUpgradeContainer::new);

    public static final RegistryObject<MaceratorUpgradeItem> MACERATOR_UPGRADE =
            ITEMS.register("macerator_upgrade", MaceratorUpgradeItem::new);
    public static final UpgradeContainerType<MaceratorUpgradeWrapper, MaceratorUpgradeContainer> MACERATOR_CONTAINER =
            new UpgradeContainerType<>(MaceratorUpgradeContainer::new);

    public ScorchedBackpacks() {
        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();
        ITEMS.register(bus);
        bus.addListener(this::commonSetup);
        bus.addListener(this::creativeContents);
        ModLoadingContext.get().registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        MinecraftForge.EVENT_BUS.addListener(ExoSuitBatteryHandler::onPlayerTick);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            UpgradeContainerRegistry.register(AMMO_UPGRADE.getId(), AMMO_CONTAINER);
            UpgradeContainerRegistry.register(MACERATOR_UPGRADE.getId(), MACERATOR_CONTAINER);
        });
    }

    private void creativeContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == ModItems.CREATIVE_TAB.getKey()) {
            event.accept(AMMO_UPGRADE);
            event.accept(MACERATOR_UPGRADE);
        }
    }
}
