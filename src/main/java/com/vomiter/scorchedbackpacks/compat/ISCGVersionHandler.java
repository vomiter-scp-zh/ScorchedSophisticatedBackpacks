package com.vomiter.scorchedbackpacks.compat;

import com.mojang.logging.LogUtils;
import com.vomiter.scorchedbackpacks.upgrade.macerator.AbstractMaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.macerator.MaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.AbstractPressUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.PressUpgradeWrapper;
import net.neoforged.fml.loading.FMLLoader;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import org.slf4j.Logger;

public interface ISCGVersionHandler {

    boolean shouldApplyMixin(String mixinClassName);

    UpgradeType<AbstractPressUpgradeWrapper<?, ?>> getPressType();

    UpgradeType<AbstractMaceratorUpgradeWrapper<?, ?>> getMaceratorType();

    static ISCGVersionHandler get(){
        return Holder.INSTANCE;
    }

    final class Holder {
        private static final ISCGVersionHandler INSTANCE = load();
        private static ISCGVersionHandler load() {
            final Logger LOGGER = LogUtils.getLogger();
            var file = FMLLoader.getLoadingModList().getModFileById("scg2_maid_compat");
            LOGGER.info("[INFO] Search result of Scorched Guns Maid Compat = {}, the mod is running with {}", file, file != null ? "ELMO's port" : "sadeast's port");
            if (file != null) return new ELMO();
            var sadeastClass = "com.vomiter.scorchedbackpacks.SadEastVersionHandler";
            try {
                return (ISCGVersionHandler) Class.forName(sadeastClass).getConstructor().newInstance();
            } catch (ReflectiveOperationException exception){
                throw new IllegalStateException("Unable to initialize " + sadeastClass, exception);
            }
        }
    }

    class ELMO implements ISCGVersionHandler{

        @Override
        public boolean shouldApplyMixin(String mixinClassName) {
            return !mixinClassName.contains("sadeast");
        }

        @Override
        public UpgradeType<AbstractPressUpgradeWrapper<?, ?>> getPressType() {
            return new UpgradeType<>(PressUpgradeWrapper::new);
        }

        @Override
        public UpgradeType<AbstractMaceratorUpgradeWrapper<?, ?>> getMaceratorType() {
            return new UpgradeType<>(MaceratorUpgradeWrapper::new);
        }
    }
}
