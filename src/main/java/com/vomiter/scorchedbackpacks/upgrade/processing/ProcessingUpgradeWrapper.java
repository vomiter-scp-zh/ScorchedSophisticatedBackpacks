package com.vomiter.scorchedbackpacks.upgrade.processing;

import net.minecraft.core.BlockPos;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.SimpleContainer;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.items.ItemStackHandler;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeItemBase;
import com.vomiter.scorchedbackpacks.upgrade.processing.MachineCrafting.CraftingPlan;
import net.minecraft.world.level.Level;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.FilterLogic;
import net.p3pp3rf1y.sophisticatedcore.upgrades.IFilteredUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.ITickableUpgrade;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import org.jetbrains.annotations.NotNull;

import javax.annotation.Nullable;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;

public abstract class ProcessingUpgradeWrapper<W extends ProcessingUpgradeWrapper<W, I, R>, I extends UpgradeItemBase<W>, R extends Recipe<RecipeInput>>
        extends UpgradeWrapperBase<W, I>
        implements ITickableUpgrade, IFilteredUpgrade {
    private final String stateTag;
    // Both powered machines consume 50 FE per working tick in SCG 0.5.5.
    public static final int FE_PER_WORK_TICK = 50;
    private final FilterLogic filter;
    private final ItemStackHandler fuel = new ItemStackHandler(1) {
        @Override
        public boolean isItemValid(int slot, @NotNull ItemStack stack) {
            return stack.getItem().getBurnTime(stack, RecipeType.SMELTING) > 0;
        }

        @Override
        protected void onContentsChanged(int slot) {
            saveState();
        }
    };
    private int burnTime;
    private int maxBurnTime;
    private boolean powered;
    private long batteryEnergyStored;
    private long batteryCapacity;
    @Nullable private ResourceLocation activeRecipe;
    private int progress;
    private int nextRecipe;
    private final ItemStackHandler previewStack = new ItemStackHandler(1){};
    private int processingTime;

    protected ProcessingUpgradeWrapper(IStorageWrapper storage, ItemStack upgrade, Consumer<ItemStack> saveHandler, String stateTag) {
        super(storage, upgrade, saveHandler);
        this.stateTag = stateTag;
        filter = new FilterLogic(upgrade, saveHandler, 9, stack -> true);
        filter.setAllowByDefault(true);
        CompoundTag state = upgrade.getOrCreateTag().getCompound(stateTag);
        fuel.deserializeNBT(state.getCompound("fuel"));
        burnTime = Math.max(0, state.getInt("burnTime"));
        maxBurnTime = Math.max(burnTime, state.getInt("maxBurnTime"));
        progress = Math.max(0, state.getInt("progress"));
        powered = state.getBoolean("powered");
        batteryEnergyStored = state.getLong("batteryEnergyStored");
        batteryCapacity = state.getLong("batteryCapacity");
        processingTime = 0;
        if (state.contains("recipe")) {
            activeRecipe = ResourceLocation.tryParse(state.getString("recipe"));
            previewStack.deserializeNBT(state.getCompound("preview"));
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
        state.put("fuel", fuel.serializeNBT());
        state.putInt("burnTime", burnTime);
        state.putInt("maxBurnTime", maxBurnTime);
        state.putInt("progress", progress);
        state.putBoolean("powered", powered);
        state.putLong("batteryEnergyStored", batteryEnergyStored);
        state.putLong("batteryCapacity", batteryCapacity);
        if (activeRecipe != null) {
            state.putString("recipe", activeRecipe.toString());
            state.put("preview", previewStack.serializeNBT());
            state.putInt("processingTime", processingTime);
        }
        upgrade.getOrCreateTag().put(stateTag, state);
        save();
    }

    @Nullable
    private R selectRecipe(Level level) {
        if (activeRecipe != null) {
            R active = level.getRecipeManager().byKey(activeRecipe)
                    .filter(getRecipeClass()::isInstance).map(getRecipeClass()::cast).orElse(null);
            if (active != null && filter.matchesFilter(active.getResultItem(level.registryAccess()))
                    && findCraftingPlan(active, level).isPresent()) {
                return active;
            }
            activeRecipe = null;
            progress = 0;
        }
        List<R> recipes = new ArrayList<>(level.getRecipeManager().getAllRecipesFor(getRecipeType()));
        recipes.removeIf(recipe -> !filter.matchesFilter(recipe.getResultItem(level.registryAccess())));
        recipes.sort(Comparator.comparing(recipe -> recipe.getId().toString()));
        for (int offset = 0; offset < recipes.size(); offset++) {
            int index = (nextRecipe + offset) % recipes.size();
            R recipe = recipes.get(index);
            if (findCraftingPlan(recipe, level).isPresent()) {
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
