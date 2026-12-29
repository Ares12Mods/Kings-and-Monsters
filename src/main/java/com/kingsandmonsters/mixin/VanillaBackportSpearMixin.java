package com.kingsandmonsters.mixin;

import com.kingsandmonsters.Config;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Mutable;
import org.spongepowered.asm.mixin.Pseudo;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Vanilla Backport leaves its spears switched off under Better Combat. Unless the config hands spears
 * to Better Combat, it is told Better Combat is not there; the flag is only used for its spears.
 */
@Pseudo
@Mixin(targets = "com.blackgear.vanillabackport.core.ModChecker", remap = false)
public abstract class VanillaBackportSpearMixin {
    @Shadow(remap = false) @Final @Mutable public static boolean BETTER_COMBAT;

    @Inject(method = "<clinit>", at = @At("TAIL"), remap = false)
    private static void kingsandmonsters$keepSpears(CallbackInfo callback) {
        if (!Config.betterCombatSpear()) {
            BETTER_COMBAT = false;
        }
    }
}
