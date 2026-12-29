package com.kingsandmonsters.mixin.client;

import com.kingsandmonsters.item.SpearStab;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.ItemInHandRenderer;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Redirect;

/** A stabbed spear stays up: no dropping out of view while the attack recharges. */
@Mixin(ItemInHandRenderer.class)
public abstract class SpearStabEquipMixin {
    @Redirect(method = "tick", at = @At(value = "INVOKE",
            target = "Lnet/minecraft/client/player/LocalPlayer;getAttackStrengthScale(F)F"))
    private float kingsandmonsters$keepUp(LocalPlayer player, float adjust) {
        ItemStack held = player.getMainHandItem();
        // The Hunter's Spear in vanilla style covers the borrowed Vanilla Backport stab too.
        boolean keep = SpearStab.showsStab(player, held)
                || (SpearStab.isSpear(held) && !SpearStab.betterCombatDrivesSpear());
        return keep ? 1.0F : player.getAttackStrengthScale(adjust);
    }
}
