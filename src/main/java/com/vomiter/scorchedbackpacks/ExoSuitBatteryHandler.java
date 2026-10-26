package com.vomiter.scorchedbackpacks;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraftforge.common.capabilities.ForgeCapabilities;
import net.minecraftforge.energy.IEnergyStorage;
import net.minecraftforge.event.TickEvent;
import net.p3pp3rf1y.sophisticatedbackpacks.api.CapabilityBackpackWrapper;
import net.p3pp3rf1y.sophisticatedbackpacks.util.PlayerInventoryProvider;
import net.p3pp3rf1y.sophisticatedcore.upgrades.battery.BatteryUpgradeWrapper;
import top.ribs.scguns.common.exosuit.ExoSuitData;
import top.ribs.scguns.common.exosuit.ExoSuitUpgrade;
import top.ribs.scguns.common.exosuit.ExoSuitUpgradeManager;
import top.ribs.scguns.item.animated.ExoSuitItem;

import java.util.HashSet;
import java.util.Set;
import java.util.UUID;

public final class ExoSuitBatteryHandler {
    private ExoSuitBatteryHandler() {}

    public static void onPlayerTick(TickEvent.PlayerTickEvent event) {
        if (event.phase != TickEvent.Phase.START || event.player.level().isClientSide
                || !event.player.isAlive() || !ServerConfig.EXOSUIT_BATTERY_SUPPLY.get()) {
            return;
        }
        supplyEquippedCore(event.player, ServerConfig.EXOSUIT_FE_PER_TICK.get());
    }

    public static int supplyEquippedCore(Player player, int limit) {
        ItemStack chest = player.getItemBySlot(EquipmentSlot.CHEST);
        if (!(chest.getItem() instanceof ExoSuitItem) || limit <= 0) {
            return 0;
        }
        CompoundTag data = ExoSuitData.getUpgradeData(chest);
        ListTag upgrades = data.getList("Upgrades", Tag.TAG_COMPOUND);
        for (int i = 0; i < upgrades.size(); i++) {
            CompoundTag entry = upgrades.getCompound(i);
            int slot = entry.getInt("Slot");
            if (slot < 0 || slot >= 4 || !entry.contains("Item", Tag.TAG_COMPOUND)) {
                continue;
            }
            ItemStack core = ItemStack.of(entry.getCompound("Item"));
            ExoSuitUpgrade definition = ExoSuitUpgradeManager.getUpgradeForItem(core);
            if (definition == null || !"power_core".equals(definition.getType())) {
                continue;
            }
            IEnergyStorage target = core.getCapability(ForgeCapabilities.ENERGY).orElse(null);
            if (target == null || !target.canReceive() || target.receiveEnergy(limit, true) <= 0) {
                return 0;
            }
            int[] remaining = {limit};
            Set<UUID> visited = new HashSet<>();
            PlayerInventoryProvider.get().runOnBackpacks(player, (backpack, inventory, identifier, backpackSlot) -> {
                backpack.getCapability(CapabilityBackpackWrapper.getCapabilityInstance()).ifPresent(wrapper -> {
                    if (wrapper.getContentsUuid().filter(uuid -> !visited.add(uuid)).isPresent()) {
                        return;
                    }
                    for (BatteryUpgradeWrapper battery : wrapper.getUpgradeHandler().getWrappersThatImplementFromMainStorage(BatteryUpgradeWrapper.class)) {
                        remaining[0] -= transferEnergy(battery, target, remaining[0]);
                        if (remaining[0] == 0) {
                            break;
                        }
                    }
                });
                return remaining[0] == 0 || target.receiveEnergy(remaining[0], true) == 0;
            });
            int transferred = limit - remaining[0];
            if (transferred > 0) {
                // getUpgradeInSlot returns a deserialized copy; persist into the actual worn chestplate.
                entry.put("Item", core.save(new CompoundTag()));
                ExoSuitData.setUpgradeData(chest, data);
                player.getInventory().setChanged();
            }
            return transferred;
        }
        return 0;
    }

    public static int transferEnergy(IEnergyStorage source, IEnergyStorage target, int limit) {
        if (limit <= 0 || source == target || !source.canExtract() || !target.canReceive()) {
            return 0;
        }
        int offered = source.extractEnergy(limit, true);
        int accepted = target.receiveEnergy(offered, true);
        if (accepted <= 0) {
            return 0;
        }
        int extracted = source.extractEnergy(accepted, false);
        int delivered = target.receiveEnergy(extracted, false);
        // Both supported storages honor simulation; retain conservation if a wrapper limits receipt further.
        if (delivered < extracted) {
            source.receiveEnergy(extracted - delivered, false);
        }
        return delivered;
    }
}
