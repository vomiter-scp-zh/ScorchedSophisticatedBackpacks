package com.vomiter.scorchedbackpacks;

import com.mojang.logging.LogUtils;
import com.vomiter.scorchedbackpacks.upgrade.macerator.AbstractMaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeItem;
import com.vomiter.scorchedbackpacks.upgrade.press.AbstractPressUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeContainer;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeContainer;
import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeItem;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.Item;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.fml.event.lifecycle.FMLCommonSetupEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredRegister;
import net.p3pp3rf1y.sophisticatedbackpacks.init.ModItems;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerRegistry;
import net.p3pp3rf1y.sophisticatedcore.common.gui.UpgradeContainerType;
import org.slf4j.Logger;

@Mod(ScorchedBackpacks.MOD_ID)
public class ScorchedBackpacks {
    public static final String MOD_ID = "scorched_sophisticated_backpacks";
    private static final DeferredRegister<Item> ITEMS = DeferredRegister.create(BuiltInRegistries.ITEM, MOD_ID);
    public static final DeferredHolder<Item, PressUpgradeItem> PRESS_UPGRADE = ITEMS.register("press_upgrade", PressUpgradeItem::new);
    public static final UpgradeContainerType<AbstractPressUpgradeWrapper<?, ?>, PressUpgradeContainer> PRESS_CONTAINER =
            new UpgradeContainerType<>(PressUpgradeContainer::new);
    public static final DeferredHolder<Item, MaceratorUpgradeItem> MACERATOR_UPGRADE =
            ITEMS.register("macerator_upgrade", MaceratorUpgradeItem::new);
    public static final UpgradeContainerType<AbstractMaceratorUpgradeWrapper<?, ?>, MaceratorUpgradeContainer> MACERATOR_CONTAINER =
            new UpgradeContainerType<>(MaceratorUpgradeContainer::new);
    public static final Logger LOGGER = LogUtils.getLogger();
    public static boolean checkedElmo = false;

    public ScorchedBackpacks(ModContainer mod, IEventBus modEventBus) {
        ITEMS.register(modEventBus);
        ScorchedBackpackDataComponents.REGISTER.register(modEventBus);
        modEventBus.addListener(this::commonSetup);
        modEventBus.addListener(this::creativeContents);
        mod.registerConfig(ModConfig.Type.SERVER, ServerConfig.SPEC);
        NeoForge.EVENT_BUS.addListener(ExoSuitBatteryHandler::onPlayerTick);
    }

    private void commonSetup(FMLCommonSetupEvent event) {
        event.enqueueWork(() -> {
            UpgradeContainerRegistry.register(PRESS_UPGRADE.getId(), PRESS_CONTAINER);
            UpgradeContainerRegistry.register(MACERATOR_UPGRADE.getId(), MACERATOR_CONTAINER);
        });
    }

    private void creativeContents(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == ((DeferredHolder<CreativeModeTab, CreativeModeTab>) ModItems.CREATIVE_TAB).getKey()) {
            event.accept(PRESS_UPGRADE.get());
            event.accept(MACERATOR_UPGRADE.get());
        }
    }
}
