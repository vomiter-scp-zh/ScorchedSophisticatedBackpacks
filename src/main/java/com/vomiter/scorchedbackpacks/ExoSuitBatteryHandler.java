package com.vomiter.scorchedbackpacks;

import com.vomiter.scorchedbackpacks.compat.SCGCommon;
import net.neoforged.neoforge.energy.IEnergyStorage;
import net.neoforged.neoforge.event.tick.PlayerTickEvent;

public final class ExoSuitBatteryHandler {
    private ExoSuitBatteryHandler() {}

    public static void onPlayerTick(PlayerTickEvent.Pre event) {
        if ( event.getEntity().level().isClientSide
                || !event.getEntity().isAlive() || !ServerConfig.EXOSUIT_BATTERY_SUPPLY.get()) {
            return;
        }
        SCGCommon.supplyEquippedCore(event.getEntity(), ServerConfig.EXOSUIT_FE_PER_TICK.get());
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
        if (delivered < extracted) {
            source.receiveEnergy(extracted - delivered, false);
        }
        return delivered;
    }
}
