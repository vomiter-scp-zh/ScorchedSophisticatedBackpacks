package com.vomiter.scorchedbackpacks.compat;

import com.mojang.logging.LogUtils;
import com.vomiter.scorchedbackpacks.upgrade.macerator.AbstractMaceratorUpgradeWrapper;
import com.vomiter.scorchedbackpacks.upgrade.press.AbstractPressUpgradeWrapper;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.loading.FMLLoader;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeType;
import org.objectweb.asm.ClassReader;
import org.objectweb.asm.tree.ClassNode;
import org.slf4j.Logger;
import top.ribs.scguns.common.exosuit.ExoSuitData;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;

public interface ISCGVersionHandler {

    static boolean shouldApplyMixin(String mixinClassName){
        return VersionHolder.IS_ELMO? !mixinClassName.contains("sadeast"): !mixinClassName.contains("elmo");
    };

    UpgradeType<AbstractPressUpgradeWrapper<?, ?>> getPressType();

    UpgradeType<AbstractMaceratorUpgradeWrapper<?, ?>> getMaceratorType();

    static ISCGVersionHandler get(){
        return Holder.INSTANCE;
    }

    final class VersionHolder {
        private static final boolean IS_ELMO = isELMO();

        private static boolean isELMO() {
            var modFile = FMLLoader.getLoadingModList()
                    .getModFileById("scguns").getFile();

            var path = modFile.findResource(
                    "top/ribs/scguns/client/screen/MaceratorRecipe.class");

            try (var stream = Files.newInputStream(path)) {
                ClassNode node = new ClassNode();
                new ClassReader(stream).accept(node,
                        ClassReader.SKIP_CODE | ClassReader.SKIP_DEBUG
                                | ClassReader.SKIP_FRAMES);

                return node.signature != null && node.signature.contains(
                        "Ltop/ribs/scguns/common/recipe/ContainerRecipeInput;");
            } catch (IOException e) {
                throw new UncheckedIOException(e);
            }
        }
    }

    final class Holder {
        private static final ISCGVersionHandler INSTANCE = load();

        private static ISCGVersionHandler load() {
            final Logger LOGGER = LogUtils.getLogger();
            boolean isElmo = VersionHolder.IS_ELMO;
            LOGGER.info("[INFO] MaceratorRecipe {} takes ContainerRecipeInput, the mod is running with {}", isElmo? "": "does not", isElmo ? "ELMO's port" : "sadeast's port");
            var sadeastClass = "com.vomiter.scorchedbackpacks.SadEastVersionHandler";
            var elmoClass = "com.vomiter.scorchedbackpacks.ELMOVersionHandler";
            try {
                var handlerClass = Class.forName(isElmo? elmoClass: sadeastClass);
                return (ISCGVersionHandler) handlerClass.getConstructor().newInstance();
            } catch (ReflectiveOperationException exception){
                throw new IllegalStateException("Unable to initialize " + sadeastClass, exception);
            }
        }
    }

    default void postCharge(ItemStack chestPiece){}
}
