package com.vomiter.scorchedbackpacks.upgrade.press;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.ForgeHooks;
import net.minecraftforge.items.ItemStackHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import org.jetbrains.annotations.NotNull;
import top.ribs.scguns.client.screen.MechanicalPressRecipe;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.function.Consumer;

public class PressUpgradeWrapper extends UpgradeWrapperBase<PressUpgradeWrapper, PressUpgradeItem>
        implements ITickableUpgrade, IFilteredUpgrade {
    private static final String STATE_TAG = "scorchedPress";
    // PoweredMechanicalPressBlockEntity consumes 50 FE per working tick in SCG 0.5.5.
    public static final int FE_PER_WORK_TICK = 50;
    private final FilterLogic filter;
    private final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return ForgeHooks.getBurnTime(stack, RecipeType.SMELTING) > 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            saveState();
        }
    };
    private int burnTime;
    private int maxBurnTime;
    private boolean powered;
    @Nullable private ResourceLocation activeRecipe;
    private int progress;
    private int nextRecipe;
    private final ItemStackHandler previewStack = new ItemStackHandler(1){};
    private int processingTime;

    public PressUpgradeWrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler) {
        super(storage, upgrade, saveHandler);
        filter = new FilterLogic(upgrade, saveHandler, 9, stack -> true);
        filter.setAllowByDefault(true);
        CompoundTag state = upgrade.getOrCreateTag().getCompound(STATE_TAG);
        fuel.deserializeNBT(state.getCompound("fuel"));
        burnTime = Math.max(0, state.getInt("burnTime"));
        maxBurnTime = Math.max(burnTime, state.getInt("maxBurnTime"));
        progress = Math.max(0, state.getInt("progress"));
        powered = state.getBoolean("powered");
        processingTime = 0;
        if (state.contains("recipe")) {
            activeRecipe = ResourceLocation.tryParse(state.getString("recipe"));
            previewStack.deserializeNBT(state.getCompound("preview"));
            processingTime = Math.max(0, state.getInt("processingTime"));
        }
    }

    @Override
    public @NotNull FilterLogic getFilterLogic() {
        return filter;
    }

    public ItemStackHandler getFuelInventory() {
        return fuel;
    }

    public ItemStackHandler getPreviewStack(){return previewStack;}

    public int getBurnTime() {
        return burnTime;
    }

    public int getMaxBurnTime() {
        return maxBurnTime;
    }

    public boolean isPowered() {
        return powered;
    }

    public int getProgress() {
        return progress;
    }

    private void saveState() {
        CompoundTag state = new CompoundTag();
        state.put("fuel", fuel.serializeNBT());
        state.putInt("burnTime", burnTime);
        state.putInt("maxBurnTime", maxBurnTime);
        state.putInt("progress", progress);
        state.putBoolean("powered", powered);
        if (activeRecipe != null) {
            state.putString("recipe", activeRecipe.toString());
            state.put("preview", previewStack.serializeNBT());
            state.putInt("processingTime", processingTime);
        }
        upgrade.getOrCreateTag().put(STATE_TAG, state);
        save();
    }

    @Nullable
    private MechanicalPressRecipe selectRecipe(Level level) {
        if (activeRecipe != null) {
            MechanicalPressRecipe active = level.getRecipeManager().byKey(activeRecipe)
                    .filter(MechanicalPressRecipe.class::isInstance).map(MechanicalPressRecipe.class::cast).orElse(null);
            if (active != null && filter.matchesFilter(active.getResultItem(level.registryAccess()))
                    && PressCrafting.findCraftingPlan(storageWrapper.getInventoryHandler(), active, level).isPresent()) {
                return active;
            }
            activeRecipe = null;
            progress = 0;
        }
        List<MechanicalPressRecipe> recipes = new ArrayList<>(level.getRecipeManager().getAllRecipesFor(MechanicalPressRecipe.Type.INSTANCE));
        recipes.removeIf(recipe -> !filter.matchesFilter(recipe.getResultItem(level.registryAccess())));
        recipes.sort(Comparator.comparing(recipe -> recipe.getId().toString()));
        for (int offset = 0; offset < recipes.size(); offset++) {
            int index = (nextRecipe + offset) % recipes.size();
            MechanicalPressRecipe recipe = recipes.get(index);
            if (PressCrafting.findCraftingPlan(storageWrapper.getInventoryHandler(), recipe, level).isPresent()) {
                activeRecipe = recipe.getId();
                progress = 0;
                nextRecipe = (index + 1) % recipes.size();
                return recipe;
            }
        }
        return null;
    }

    private void igniteFuel() {
        ItemStack stack = fuel.getStackInSlot(0);
        int duration = ForgeHooks.getBurnTime(stack, RecipeType.SMELTING);
        if (duration <= 0) {
            return;
        }
        burnTime = duration;
        maxBurnTime = duration;
        // Match MechanicalPressBlockEntity.burnFuel, including fuel container handling.
        if (stack.hasCraftingRemainingItem()) {
            fuel.setStackInSlot(0, stack.getCraftingRemainingItem());
        } else {
            fuel.extractItem(0, 1, false);
        }
    }

    private boolean consumeBatteryEnergy() {
        // Type wrappers are local to this storage and exclude disabled batteries.
        List<BatteryUpgradeWrapper> batteries = storageWrapper.getUpgradeHandler().getTypeWrappers(BatteryUpgradeItem.TYPE);
        int remaining = FE_PER_WORK_TICK;
        for (BatteryUpgradeWrapper battery : batteries) {
            remaining -= battery.extractEnergy(remaining, true);
        }
        if (remaining > 0) {
            return false;
        }
        remaining = FE_PER_WORK_TICK;
        for (BatteryUpgradeWrapper battery : batteries) {
            remaining -= battery.extractEnergy(remaining, false);
            if (remaining == 0) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void tick(@Nullable Entity entity, Level level, @NotNull BlockPos pos) {
        if (level.isClientSide || !isEnabled()) {
            return;
        }
        boolean hadState = burnTime > 0 || progress > 0 || powered || activeRecipe != null;
        powered = false;
        // Once lit, fuel keeps burning even while idle or output-blocked.
        boolean wasBurning = burnTime > 0;
        if (wasBurning) {
            burnTime--;
        }
        MechanicalPressRecipe recipe = selectRecipe(level);
        previewStack.setStackInSlot(
                0,
                recipe == null
                        ? ItemStack.EMPTY
                        : recipe.getResultItem(level.registryAccess()).copy()
        );

        if (recipe != null) {
            // Like the fuel press, do not ignite a replacement on the tick the old fuel expires.
            if (!wasBurning) {
                igniteFuel();
            }
            setProcessingTime(recipe.getProcessingTime());
            powered = burnTime <= 0 && consumeBatteryEnergy();
            if (burnTime > 0 || powered) {
                // No minimum-time override or selection-only tick: exactly processingTime work ticks.
                if (++progress >= Math.max(1, recipe.getProcessingTime())) {
                    PressCrafting.craft(storageWrapper.getInventoryHandler(), recipe, level);
                    activeRecipe = null;
                    progress = 0;
                }
            } else if (!wasBurning) {
                // The original fuel press preserves progress on the tick burnTime reaches zero;
                // replacement fuel is ignited on the following tick.
                progress = 0;
            }
        }
        if (hadState || burnTime > 0 || powered || activeRecipe != null) {
            saveState();
        }
    }

    @Override
    public void setEnabled(boolean enabled) {
        activeRecipe = null;
        progress = 0;
        powered = false;
        saveState();
        super.setEnabled(enabled);
    }

    public int getProcessingTime() {
        return processingTime;
    }

    public void setProcessingTime(int processingTime) {
        this.processingTime = processingTime;
    }
}
