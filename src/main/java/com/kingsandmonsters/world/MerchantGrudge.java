package com.kingsandmonsters.world;

/** How much the Ogre Merchant's trade routes shun a player who has killed one before. */
public final class MerchantGrudge {
    /** Each earlier killing halves the chance he is sent their way, down to this share. */
    public static final float MIN_VISIT_SHARE = 0.1F;
    /** How far from a known killer he keeps, as a wary walk and not a panic. */
    public static final float WARY_DISTANCE = 7.0F;

    private MerchantGrudge() {}

    public static float visitChance(float baseChance, int kills) {
        if (kills <= 0) {
            return baseChance;
        }
        return baseChance * Math.max(MIN_VISIT_SHARE, (float) Math.pow(0.5, kills));
    }
}
