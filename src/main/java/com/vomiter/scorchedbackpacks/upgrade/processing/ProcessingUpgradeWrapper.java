package com.vomiter.scorchedbackpacks.upgrade.processing;

import com.vomiter.scorchedbackpacks.ScorchedBackpackDataComponents;
import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting.CraftingPlan;
import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.items.ComponentItemHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.init.ModCoreDataComponents;
import net.p3pp3rf1y.sophisticatedcore.upgrades.*;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public abstract class ProcessingUpgradeWrapper<W extends ProcessingUpgradeWrapper<W, I, R, RIN>, I extends UpgradeItemBase<W>, R extends Recipe<RIN>, RIN extends RecipeInput>
        extends UpgradeWrapperBase<W, I>
        implements ITickableUpgrade, IFilteredUpgrade {
    // Both powered machines consume 50 FE per working tick in SCG 0.5.5.
    public static final int FE_PER_WORK_TICK = 50;
    private final FilterLogic filter;
    private final ComponentItemHandler fuel;
    private int burnTime;
    private int maxBurnTime;
    private boolean powered;
    private long batteryEnergyStored;
    private long batteryCapacity;
    @Nullable private ResourceLocation activeRecipe;
    private int progress;
    private int nextRecipe;
    private final ComponentItemHandler previewStack;
    private int processingTime;

    protected ProcessingUpgradeWrapper(
            IStorageWrapper storage, ItemStack upgrade,
            Consumer<ItemStack> saveHandler) {
        super(storage, upgrade, saveHandler);

        fuel = new ComponentItemHandler(
                upgrade, ScorchedBackpackDataComponents.FUEL.get(), 1) {
            @Override
            public boolean isItemValid(int slot, ItemStack stack) {
                return stack.getBurnTime(RecipeType.SMELTING) > 0;
            }

            @Override
            protected void onContentsChanged(int slot,
                                             ItemStack oldStack, ItemStack newStack) {
                super.onContentsChanged(slot, oldStack, newStack);
                save();
            }
        };
        previewStack = new ComponentItemHandler(
                upgrade, ScorchedBackpackDataComponents.PREVIEW.get(), 1);

        filter = new FilterLogic(upgrade, saveHandler, 9,
                ModCoreDataComponents.FILTER_ATTRIBUTES);
        filter.setAllowByDefault(true);

        CompoundTag state = upgrade.getOrDefault(
                ScorchedBackpackDataComponents.PROCESSING_STATE, new CompoundTag());
        burnTime = Math.max(0, state.getInt("burnTime"));
        maxBurnTime = Math.max(burnTime, state.getInt("maxBurnTime"));
        progress = Math.max(0, state.getInt("progress"));
        powered = state.getBoolean("powered");
        batteryEnergyStored = state.getLong("batteryEnergyStored");
        batteryCapacity = state.getLong("batteryCapacity");
        processingTime = 0;
        if (state.contains("recipe")) {
            activeRecipe = ResourceLocation.tryParse(state.getString("recipe"));
            processingTime = Math.max(0, state.getInt("processingTime"));
        }
    }

    protected abstract RecipeType<R> getRecipeType();

    protected abstract Class<R> getRecipeClass();

    protected abstract int getProcessingTime(R recipe);

    protected abstract Optional<CraftingPlan> findCraftingPlan(R recipe, Level level);

    @Override
    public @NotNull FilterLogic getFilterLogic() {
        return filter;
    }

    public ComponentItemHandler getFuelInventory() {
        return fuel;
    }

    public ComponentItemHandler getPreviewStack(){return previewStack;}

    public int getBurnTime() {
        return burnTime;
    }

    public int getMaxBurnTime() {
        return maxBurnTime;
    }

    public boolean isPowered() {
        return powered;
    }

    public long getBatteryEnergyStored() {
        return batteryEnergyStored;
    }

    public long getBatteryCapacity() {
        return batteryCapacity;
    }

    private boolean updateBatteryState() {
        long energy = 0;
        long capacity = 0;
        for (BatteryUpgradeWrapper battery : storageWrapper.getUpgradeHandler().getTypeWrappers(BatteryUpgradeItem.TYPE)) {
            energy += battery.getEnergyStored();
            capacity += battery.getMaxEnergyStored();
        }
        boolean changed = energy != batteryEnergyStored || capacity != batteryCapacity;
        batteryEnergyStored = energy;
        batteryCapacity = capacity;
        return changed;
    }

    public int getProgress() {
        return progress;
    }

    private void saveState() {
        CompoundTag state = new CompoundTag();
        state.putInt("burnTime", burnTime);
        state.putInt("maxBurnTime", maxBurnTime);
        state.putInt("progress", progress);
        state.putBoolean("powered", powered);
        state.putLong("batteryEnergyStored", batteryEnergyStored);
        state.putLong("batteryCapacity", batteryCapacity);
        if (activeRecipe != null) {
            state.putString("recipe", activeRecipe.toString());
            state.putInt("processingTime", processingTime);
        }
        upgrade.set(ScorchedBackpackDataComponents.PROCESSING_STATE, state);
        save();
    }

    @Nullable
    private R selectRecipe(Level level) {
        if (activeRecipe != null) {
            R active = level.getRecipeManager().byKey(activeRecipe)
                    .map(RecipeHolder::value)
                    .filter(getRecipeClass()::isInstance).map(getRecipeClass()::cast).orElse(null);
            if (active != null && filter.matchesFilter(active.getResultItem(level.registryAccess()))
                    && findCraftingPlan(active, level).isPresent()) {
                return active;
            }
            activeRecipe = null;
            progress = 0;
        }
        List<RecipeHolder<R>> recipeHolders = new ArrayList<>(level.getRecipeManager().getAllRecipesFor(getRecipeType()));
        recipeHolders.removeIf(holder -> !filter.matchesFilter(holder.value().getResultItem(level.registryAccess())));
        recipeHolders.sort(Comparator.comparing(holder -> holder.id().toString()));
        for (int offset = 0; offset < recipeHolders.size(); offset++) {
            int index = (nextRecipe + offset) % recipeHolders.size();
            RecipeHolder<R> recipeHolder = recipeHolders.get(index);
            if (findCraftingPlan(recipeHolder.value(), level).isPresent()) {
                activeRecipe = recipeHolder.id();
                progress = 0;
                nextRecipe = (index + 1) % recipeHolders.size();
                return recipeHolder.value();
            }
        }
        return null;
    }

    private void igniteFuel() {
        ItemStack stack = fuel.getStackInSlot(0);
        int duration = stack.getBurnTime(RecipeType.SMELTING);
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
        R recipe = selectRecipe(level);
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
            setProcessingTime(getProcessingTime(recipe));
            powered = burnTime <= 0 && consumeBatteryEnergy();
            if (burnTime > 0 || powered) {
                // No minimum-time override or selection-only tick: exactly processingTime work ticks.
                if (++progress >= Math.max(1, getProcessingTime(recipe))) {
                    findCraftingPlan(recipe, level).ifPresent(plan ->
                            MachineCrafting.craft(storageWrapper.getInventoryHandler(), plan, level));
                    activeRecipe = null;
                    progress = 0;
                }
            } else if (!wasBurning) {
                // The original fuel press preserves progress on the tick burnTime reaches zero;
                // replacement fuel is ignited on the following tick.
                progress = 0;
            }
        }
        // Snapshot after this tick's extraction; also sync charging/removal while idle.
        boolean batteryChanged = updateBatteryState();
        if (hadState || burnTime > 0 || powered || activeRecipe != null || batteryChanged) {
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
