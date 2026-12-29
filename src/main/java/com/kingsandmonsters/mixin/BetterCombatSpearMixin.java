package com.kingsandmonsters.mixin;

import com.kingsandmonsters.item.SpearStab;
import net.bettercombat.api.WeaponAttributes;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemStack;
import net.neoforged.fml.ModList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Unless the config hands it over, Better Combat does not see the Hunter's Spear, or Vanilla Backport's spears, as its weapons. */
@Pseudo
@Mixin(targets = "net.bettercombat.logic.WeaponRegistry", remap = false)
public abstract class BetterCombatSpearMixin {
    @Inject(method = "getAttributes(Lnet/minecraft/world/item/ItemStack;)Lnet/bettercombat/api/WeaponAttributes;",
            at = @At("HEAD"), cancellable = true, remap = false)
    private static void kingsandmonsters$leaveSpearAlone(ItemStack stack,
            CallbackInfoReturnable<WeaponAttributes> callback) {
        if (!stack.isEmpty() && !SpearStab.betterCombatDrivesSpear()
                && (SpearStab.isSpear(stack) || isBackportSpear(stack))) {
            callback.setReturnValue(null);
        }
    }

    private static boolean isBackportSpear(ItemStack stack) {
        var id = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return com.kingsandmonsters.compat.backport.SpearBackportCompat.loaded() && id.getNamespace().equals("minecraft")
                && id.getPath().endsWith("_spear");
    }
}
