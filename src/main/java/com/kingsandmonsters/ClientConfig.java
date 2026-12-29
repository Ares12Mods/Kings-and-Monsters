package com.kingsandmonsters;

import java.util.LinkedHashMap;
import java.util.Map;
import net.minecraftforge.common.ForgeConfigSpec;

/** Client-only presentation settings. */
public final class ClientConfig {
    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();

    public static final ForgeConfigSpec.BooleanValue SHOW_CUSTOM_TOOLTIPS;
    public static final ForgeConfigSpec.BooleanValue SHOW_ENCHANTMENT_DESCRIPTIONS;
    public static final ForgeConfigSpec.BooleanValue SHOW_JADE_FOR_OGRE_KING;
    public static final ForgeConfigSpec.BooleanValue BOSS_MUSIC_ENABLED;
    public static final ForgeConfigSpec.BooleanValue USE_CUSTOM_EFFECT_PARTICLES;

    static final ForgeConfigSpec SPEC;
    /** Where each setting sat before 2.2.0, so existing files keep their values. */
    static final Map<ForgeConfigSpec.ConfigValue<?>, String> LEGACY = new LinkedHashMap<>();

    static {
        BUILDER.push("Screen");
        SHOW_CUSTOM_TOOLTIPS = BUILDER.comment("The mod's styled item tooltips. Off leaves only the vanilla lines.")
                .define("showCustomTooltips", true);
        LEGACY.put(SHOW_CUSTOM_TOOLTIPS, "showCustomTooltips");
        SHOW_ENCHANTMENT_DESCRIPTIONS = BUILDER.comment("Describe the mod's enchantments on books. Turn off if another mod already does.")
                .define("showEnchantmentDescriptions", true);
        LEGACY.put(SHOW_ENCHANTMENT_DESCRIPTIONS, "showEnchantmentDescriptions");
        SHOW_JADE_FOR_OGRE_KING = BUILDER.comment("Show Jade's box when looking at the Ogre King, who already has a boss bar.")
                .define("showJadeForOgreKing", false);
        LEGACY.put(SHOW_JADE_FOR_OGRE_KING, "showJadeForOgreKing");
        BUILDER.pop();
        BUILDER.push("Sound and Particles");
        BOSS_MUSIC_ENABLED = BUILDER.comment("Play the Ogre King's boss music.")
                .define("bossMusicEnabled", true);
        LEGACY.put(BOSS_MUSIC_ENABLED, "bossMusicEnabled");
        USE_CUSTOM_EFFECT_PARTICLES = BUILDER.comment("Animated particles for Bleeding, Dazed and Bogrot. Off uses simple vanilla ones.")
                .define("useCustomEffectParticles", true);
        LEGACY.put(USE_CUSTOM_EFFECT_PARTICLES, "useCustomEffectParticles");
        BUILDER.pop();
        SPEC = BUILDER.build();
    }

    private ClientConfig() {
    }

    public static boolean bossMusicEnabled() {
        return !SPEC.isLoaded() || BOSS_MUSIC_ENABLED.get();
    }

    public static boolean showCustomTooltips() {
        return !SPEC.isLoaded() || SHOW_CUSTOM_TOOLTIPS.get();
    }

    public static boolean showEnchantmentDescriptions() {
        return showCustomTooltips() && (!SPEC.isLoaded() || SHOW_ENCHANTMENT_DESCRIPTIONS.get());
    }

    public static boolean showJadeForOgreKing() {
        return SPEC.isLoaded() && SHOW_JADE_FOR_OGRE_KING.get();
    }

    public static boolean useCustomEffectParticles() {
        return !SPEC.isLoaded() || USE_CUSTOM_EFFECT_PARTICLES.get();
    }
}
