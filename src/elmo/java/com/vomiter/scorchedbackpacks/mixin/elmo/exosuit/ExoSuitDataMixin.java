package com.vomiter.scorchedbackpacks.mixin.elmo.exosuit;

import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import top.ribs.scguns.common.exosuit.ExoSuitData;

import java.util.Map;

@Mixin(value = ExoSuitData.class, remap = false)
public interface ExoSuitDataMixin{
    @Accessor("SLOT_CACHE")
    static Map<Integer, ?> getSlotCache() {
        throw new AssertionError();
    }
}
