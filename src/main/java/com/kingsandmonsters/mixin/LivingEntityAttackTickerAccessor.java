package com.kingsandmonsters.mixin;

import net.minecraft.world.entity.LivingEntity;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

/** Lets one stab hit everything it passes through at the same charge. */
@Mixin(LivingEntity.class)
public interface LivingEntityAttackTickerAccessor {
    @Accessor("attackStrengthTicker")
    int kingsandmonsters$getAttackStrengthTicker();

    @Accessor("attackStrengthTicker")
    void kingsandmonsters$setAttackStrengthTicker(int ticks);
}
