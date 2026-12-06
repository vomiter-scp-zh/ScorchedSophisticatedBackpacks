package com.vomiter.scorchedbackpacks.mixin.battery;

import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.EnergyStorage;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.items.ItemHandlerHelper;
import net.minecraftforge.items.ItemStackHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedcore.util.NBTHelper;
import net.p3pp3rf1y.sophisticatedcore.util.RecipeHelper;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ribs.scguns.client.screen.LightningBatteryRecipe;

import javax.annotation.Nullable;
import java.util.function.Consumer;

@Mixin(value = BatteryUpgradeWrapper.class, remap = false)
public abstract class BatteryUpgradeWrapperMixin extends UpgradeWrapperBase<BatteryUpgradeWrapper, BatteryUpgradeItem> {
    @Unique
    private static final String SCORCHED_VIRTUAL_ENERGY_TAG = "scorchedLightningBatteryEnergy";

    @Shadow @Final private ItemStackHandler inventory;
    @Shadow private int energyStored;

    protected BatteryUpgradeWrapperMixin(IStorageWrapper storageWrapper, ItemStack upgrade,
                                         Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Shadow public abstract int getMaxEnergyStored();

    @Shadow
    private void receiveFromStorage(IEnergyStorage energyStorage) {}

    @Shadow
    private void extractToStorage(IEnergyStorage energyStorage) {}

    @Inject(method = "isValidEnergyItem", at = @At("HEAD"), cancellable = true)
    private void scorched$allowLightningBatteryInput(ItemStack stack, boolean isOutput,
                                                     CallbackInfoReturnable<Boolean> cir) {
        if (isOutput && !RecipeHelper.getRecipesOfType(LightningBatteryRecipe.Type.INSTANCE,
                new SimpleContainer(stack)).isEmpty()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void scorched$chargeLightningBattery(@Nullable Entity entity, Level level, BlockPos pos,
                                                 CallbackInfo ci) {
        if (level.isClientSide) {
            return;
        }
        ItemStack input = inventory.getStackInSlot(BatteryUpgradeWrapper.OUTPUT_SLOT);
        SimpleContainer recipeInput = new SimpleContainer(input);
        LightningBatteryRecipe recipe = level.getRecipeManager()
                .getRecipeFor(LightningBatteryRecipe.Type.INSTANCE, recipeInput, level).orElse(null);
        if (recipe == null) {
            return;
        }
        // Replace only recipe inputs' output charging; preserve the original input charging path.
        ci.cancel();
        if (energyStored < getMaxEnergyStored()) {
            inventory.getStackInSlot(BatteryUpgradeWrapper.INPUT_SLOT)
                    .getCapability(ForgeCapabilities.ENERGY).ifPresent(this::receiveFromStorage);
        }

        int stored = NBTHelper.getInt(upgrade, SCORCHED_VIRTUAL_ENERGY_TAG).orElse(0);
        int required = recipe.getEnergyUse();
        // Retain prepaid FE even when switching to a cheaper recipe or temporarily removing its input.
        EnergyStorage virtualStorage = new EnergyStorage(Math.max(required, stored), Integer.MAX_VALUE, 0, stored);
        extractToStorage(virtualStorage);
        boolean complete = virtualStorage.getEnergyStored() >= required;
        int remainingEnergy = virtualStorage.getEnergyStored() - (complete ? required : 0);
        if (remainingEnergy != stored) {
            NBTHelper.setInteger(upgrade, SCORCHED_VIRTUAL_ENERGY_TAG, remainingEnergy);
        }
        if (complete) {
            ItemStack result = recipe.assemble(recipeInput, level.registryAccess());
            inventory.extractItem(BatteryUpgradeWrapper.OUTPUT_SLOT, 1, false);
            scorched$storeResult(result, level, pos);
        }
        if (remainingEnergy != stored) {
            save();
        }
    }

    @Unique
    private void scorched$storeResult(ItemStack result, Level level, BlockPos pos) {
        ItemStack remaining = result.copy();
        ItemStack existing = inventory.getStackInSlot(BatteryUpgradeWrapper.OUTPUT_SLOT);
        if (existing.isEmpty() || ItemHandlerHelper.canItemStacksStack(existing, remaining)) {
            int limit = Math.min(inventory.getSlotLimit(BatteryUpgradeWrapper.OUTPUT_SLOT), remaining.getMaxStackSize());
            int inserted = Math.min(remaining.getCount(), Math.max(0, limit - existing.getCount()));
            if (inserted > 0) {
                // A recipe result need not itself be chargeable. The slot's player-insertion filter
                // does not apply to internally produced items; its one-item limit still does.
                ItemStack output = existing.isEmpty() ? remaining.copyWithCount(inserted)
                        : existing.copyWithCount(existing.getCount() + inserted);
                inventory.setStackInSlot(BatteryUpgradeWrapper.OUTPUT_SLOT, output);
                remaining.shrink(inserted);
            }
        }
        remaining = InventoryHelper.insertIntoInventory(remaining, storageWrapper.getInventoryHandler(), false);
        if (!remaining.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, remaining);
        }
    }
}
