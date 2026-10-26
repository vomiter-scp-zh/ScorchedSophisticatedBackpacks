package com.vomiter.scorchedbackpacks.upgrade;

import com.vomiter.scorchedbackpacks.ServerConfig;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import top.ribs.scguns.client.screen.MechanicalPressRecipe;
import top.ribs.scguns.item.IAmmo;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public class AmmoUpgradeWrapper extends UpgradeWrapperBase<AmmoUpgradeWrapper, AmmoUpgradeItem>
        implements ITickableUpgrade, IFilteredUpgrade {
    private final FilterLogic filter;
    @Nullable private ResourceLocation activeRecipe;
    private int progress;
    private int nextRecipe;

    public AmmoUpgradeWrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
        super(storage, upgrade, saveHandler);
        filter = new FilterLogic(upgrade, saveHandler, 9, stack -> stack.getItem() instanceof IAmmo);
        filter.setAllowByDefault(true);
    }

    @Override
    public FilterLogic getFilterLogic() {
        return filter;
    }

    @Override
    public void tick(@Nullable Entity entity, Level level, BlockPos pos) {
        if (level.isClientSide || !isEnabled() || isInCooldown(level)) {
            return;
        }
        if (activeRecipe != null) {
            MechanicalPressRecipe active = level.getRecipeManager().byKey(activeRecipe)
                    .filter(MechanicalPressRecipe.class::isInstance).map(MechanicalPressRecipe.class::cast).orElse(null);
            if (active != null && filter.matchesFilter(active.getResultItem(level.registryAccess()))) {
                if (++progress >= Math.max(ServerConfig.MIN_CRAFT_TICKS.get(), active.getProcessingTime())) {
                    AmmoCrafting.craft(storageWrapper.getInventoryHandler(), active, level);
                    activeRecipe = null;
                    progress = 0;
                }
                return;
            }
            activeRecipe = null;
            progress = 0;
        }
        List<MechanicalPressRecipe> recipes = new ArrayList<>(level.getRecipeManager().getAllRecipesFor(MechanicalPressRecipe.Type.INSTANCE));
        recipes.removeIf(recipe -> !(recipe.getResultItem(level.registryAccess()).getItem() instanceof IAmmo)
                || !filter.matchesFilter(recipe.getResultItem(level.registryAccess())));
        recipes.sort(Comparator.comparing(recipe -> recipe.getId().toString()));
        for (int offset = 0; offset < recipes.size(); offset++) {
            int index = (nextRecipe + offset) % recipes.size();
            MechanicalPressRecipe recipe = recipes.get(index);
            if (AmmoCrafting.plan(storageWrapper.getInventoryHandler(), recipe, level).isPresent()) {
                activeRecipe = recipe.getId();
                progress = 0;
                nextRecipe = (index + 1) % recipes.size();
                return;
            }
        }
        setCooldown(level, 20);
    }

    @Override
    public void setEnabled(boolean enabled) {
        activeRecipe = null;
        progress = 0;
        super.setEnabled(enabled);
    }
}
