package com.kingsandmonsters.item;

import net.minecraft.world.damagesource.DamageSource;

import java.lang.reflect.Method;

/** Reads Daedelus's per-hit critical flag without a required mod dependency. */
final class CriticalStrikeCompat {
    private static final Method IS_CRITICAL = findCriticalMethod();

    private CriticalStrikeCompat() {}

    static boolean isCritical(DamageSource source) {
        if (IS_CRITICAL == null || !IS_CRITICAL.getDeclaringClass().isInstance(source)) {
            return false;
        }
        try {
            return Boolean.TRUE.equals(IS_CRITICAL.invoke(source));
        } catch (ReflectiveOperationException exception) {
            return false;
        }
    }

    private static Method findCriticalMethod() {
        try {
            return Class.forName("net.critical_strike.api.CriticalDamageSource", false,
                    CriticalStrikeCompat.class.getClassLoader()).getMethod("rng_isCritical");
        } catch (ReflectiveOperationException | LinkageError exception) {
            return null;
        }
    }
}
