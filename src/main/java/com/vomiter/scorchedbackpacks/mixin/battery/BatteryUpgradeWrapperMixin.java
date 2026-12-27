package com.vomiter.scorchedbackpacks.mixin.battery;

import com.vomiter.scorchedbackpacks.ScorchedBackpackDataComponents;
import net.minecraft.core.BlockPos;
import net.minecraft.world.Containers;
import net.minecraft.world.SimpleContainer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.capabilities.Capabilities;
import net.neoforged.neoforge.energy.EnergyStorage;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.items.IItemHandler;
import net.p3pp3rf1y.sophisticatedcore.api.IStorageWrapper;
import net.p3pp3rf1y.sophisticatedcore.upgrades.UpgradeWrapperBase;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeItem;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import net.p3pp3rf1y.sophisticatedcore.util.InventoryHelper;
import net.p3pp3rf1y.sophisticatedcore.util.RecipeHelper;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;
import top.ribs.scguns.client.screen.LightningBatteryRecipe;
import top.ribs.scguns.common.recipe.ContainerRecipeInput;

import javax.annotation.Nullable;
import java.util.Optional;
import java.util.function.Consumer;

@Mixin(value = BatteryUpgradeWrapper.class, remap = false)
public abstract class BatteryUpgradeWrapperMixin extends UpgradeWrapperBase<BatteryUpgradeWrapper, BatteryUpgradeItem> {
    @Unique
    private static final String SCORCHED_VIRTUAL_ENERGY_TAG = "scorchedLightningBatteryEnergy";

    @Shadow private int energyStored;

    protected BatteryUpgradeWrapperMixin(IStorageWrapper storageWrapper, ItemStack upgrade,
                                         Consumer<ItemStack> upgradeSaveHandler) {
        super(storageWrapper, upgrade, upgradeSaveHandler);
    }

    @Shadow public abstract int getMaxEnergyStored();

    @Shadow
    protected abstract void extractToStorage(ItemStack energyContainer, IEnergyStorage energyStorage);

    @Shadow
    protected abstract void receiveFromStorage(ItemStack energyContainer, IEnergyStorage energyStorage);

    @Shadow
    public abstract IItemHandler getInventory();

    @Inject(method = "isValidEnergyItem", at = @At("HEAD"), cancellable = true)
    private void scorched$allowLightningBatteryInput(ItemStack stack, boolean isOutput,
                                                     CallbackInfoReturnable<Boolean> cir) {
        ContainerRecipeInput recipeInput = new ContainerRecipeInput(new SimpleContainer(stack));

        if (isOutput && !RecipeHelper.getRecipesOfType(LightningBatteryRecipe.Type.INSTANCE,
                recipeInput).isEmpty()) {
            cir.setReturnValue(true);
        }
    }

    @Inject(method = "tick", at = @At("HEAD"), cancellable = true)
    private void scorched$chargeLightningBattery(@Nullable Entity entity, Level level, BlockPos pos,
                                                 CallbackInfo ci) {
        if (level.isClientSide) {
            return;
        }

        ItemStack toReceiveEnergy = getInventory().getStackInSlot(BatteryUpgradeWrapper.OUTPUT_SLOT);
        ContainerRecipeInput recipeInput = new ContainerRecipeInput(new SimpleContainer(toReceiveEnergy));
        LightningBatteryRecipe recipe = level.getRecipeManager()
                .getRecipeFor(LightningBatteryRecipe.Type.INSTANCE, recipeInput, level)
                .map(RecipeHolder::value)
                .orElse(null);
        if (recipe == null) {
            return;
        }
        // Replace only recipe inputs' output charging; preserve the original input charging path.
        ci.cancel();

        if (energyStored < getMaxEnergyStored()) {
            ItemStack energyContainer = getInventory()
                    .getStackInSlot(BatteryUpgradeWrapper.INPUT_SLOT);
            IEnergyStorage source = energyContainer
                    .getCapability(Capabilities.EnergyStorage.ITEM);
            if (source != null) {
                receiveFromStorage(energyContainer, source);
            }
        }

        int stored = Optional.ofNullable(upgrade.get(ScorchedBackpackDataComponents.LIGHTNING_BATTERY_ENERGY)).orElse(0);
        int required = recipe.getEnergyUse();
        // Retain prepaid FE even when switching to a cheaper recipe or temporarily removing its input.
        EnergyStorage virtualStorage = new EnergyStorage(Math.max(required, stored), Integer.MAX_VALUE, 0, stored);
        extractToStorage(toReceiveEnergy, virtualStorage);
        boolean complete = virtualStorage.getEnergyStored() >= required;
        int remainingEnergy = virtualStorage.getEnergyStored() - (complete ? required : 0);
        if (remainingEnergy != stored) {
            upgrade.set(ScorchedBackpackDataComponents.LIGHTNING_BATTERY_ENERGY, remainingEnergy);
        }
        if (complete) {
            ItemStack result = recipe.assemble(recipeInput, level.registryAccess());
            getInventory().extractItem(BatteryUpgradeWrapper.OUTPUT_SLOT, 1, false);
            scorched$storeResult(result, level, pos);
        }
        if (remainingEnergy != stored) {
            save();
        }
    }

    @Unique
    private void scorched$storeResult(ItemStack result, Level level, BlockPos pos) {
        ItemStack remaining = result.copy();
        remaining = InventoryHelper.insertIntoInventory(remaining, storageWrapper.getInventoryHandler(), false);
        if (!remaining.isEmpty()) {
            Containers.dropItemStack(level, pos.getX() + 0.5, pos.getY() + 0.5, pos.getZ() + 0.5, remaining);
        }
    }
}
