package com.kingsandmonsters.enchantment;

/** The numbers behind Thickhide: a flat cut from every hit, summed over the worn pieces. */
public final class ThickhideRules {
    public static final float REDUCTION_PER_LEVEL = 0.6F;
    /** A hit is never cut by more than this share. A full set at level III cuts 70% off any hit up to about 10 damage,
     * which beats Protection IV's 64%, then falls behind it: the flat cut is 7.2 however hard the hit lands. */
    public static final float MAX_SHARE = 0.7F;

    private ThickhideRules() {}

    public static float reduction(int totalLevels, float amount) {
        if (totalLevels <= 0 || amount <= 0.0F) {
            return 0.0F;
        }
        return Math.min(REDUCTION_PER_LEVEL * totalLevels, amount * MAX_SHARE);
    }
}
