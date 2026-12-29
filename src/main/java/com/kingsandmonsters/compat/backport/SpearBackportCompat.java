package com.kingsandmonsters.compat.backport;

import com.kingsandmonsters.KingsAndMonsters;
import java.nio.file.Files;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.fml.loading.FMLLoader;
import net.minecraftforge.fml.loading.moddiscovery.ModFileInfo;
import net.minecraftforge.registries.ForgeRegistries;

/**
 * With Vanilla Backport installed the Hunter's Spear takes that mod's Lunge, so a pack only has one.
 * The stab stays this mod's own: on 1.20.1 that mod ties its stab to its own spear items. Nothing is linked.
 */
public final class SpearBackportCompat {
    private static final ResourceLocation LUNGE = new ResourceLocation("minecraft", "lunge");
    private static final String UTILS =
            "com/blackgear/vanillabackport/common/level/items/enchantment/EnchantmentUtils.class";

    private SpearBackportCompat() {
    }

    /** Whether that mod is installed in a version that has spears and Lunge; older ones have neither. */
    public static boolean loaded() {
        ModFileInfo mod = FMLLoader.getLoadingModList().getModFileById("vanillabackport");
        return mod != null && Files.exists(mod.getFile().findResource(UTILS.split("/")));
    }

    /** That mod's Lunge, or null if it has none. */
    public static Enchantment lungeEnchantment() {
        return ForgeRegistries.ENCHANTMENTS.getValue(LUNGE);
    }

    /** Runs that mod's own Lunge, so its conditions, cost, push and sounds are exactly its own. */
    public static void lunge(ServerPlayer player) {
        try {
            Class.forName("com.blackgear.vanillabackport.common.level.items.enchantment.EnchantmentUtils")
                    .getMethod("doPostPiercingAttack", ServerLevel.class, LivingEntity.class)
                    .invoke(null, player.serverLevel(), player);
        } catch (ReflectiveOperationException exception) {
            KingsAndMonsters.LOGGER.warn("Could not run Vanilla Backport's Lunge", exception);
        }
    }
}
