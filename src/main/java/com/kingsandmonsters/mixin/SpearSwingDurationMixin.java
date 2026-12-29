package com.kingsandmonsters.mixin;

import com.kingsandmonsters.item.SpearStab;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** A stab lasts as long as the spear takes to recharge, not the quick six ticks of a swing. */
@Mixin(LivingEntity.class)
public abstract class SpearSwingDurationMixin {
    @Inject(method = "getCurrentSwingDuration", at = @At("HEAD"), cancellable = true)
    private void kingsandmonsters$stabDuration(CallbackInfoReturnable<Integer> callback) {
        if ((Object) this instanceof Player player && SpearStab.showsStab(player, player.getMainHandItem())) {
            callback.setReturnValue(Math.round(player.getCurrentItemAttackStrengthDelay()));
        }
    }
}
