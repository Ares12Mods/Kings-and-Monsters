package com.kingsandmonsters.compat.backport;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.ModItems;
import java.nio.file.Files;
import java.util.Set;
import net.minecraft.core.component.DataComponentPatch;
import net.minecraft.core.component.TypedDataComponent;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.core.Holder;
import net.neoforged.fml.loading.FMLLoader;
import net.neoforged.fml.loading.moddiscovery.ModFileInfo;
import net.neoforged.neoforge.event.ModifyDefaultComponentsEvent;

/**
 * Gives the Hunter's Spear the vanilla stab, reach and Lunge when Vanilla Backport adds spears and
 * Better Combat is not there to animate it. Nothing from either mod is linked.
 */
public final class SpearBackportCompat {
    private static final ResourceLocation BACKPORT_SPEAR = ResourceLocation.withDefaultNamespace("iron_spear");
    private static final ResourceLocation LUNGE = ResourceLocation.withDefaultNamespace("lunge");
    private static final String UTILS =
            "com/blackgear/vanillabackport/common/registries/enchantment/EnchantmentUtils.class";
    /** The jab only. The held charge stays out, because right-click throws this spear. */
    private static final Set<String> STAB_PARTS = Set.of(
            "piercing_weapon", "attack_range", "minimum_attack_charge", "minimum_attack_range", "swing_animation", "damage_type");

    private SpearBackportCompat() {
    }

    /** Whether that mod is installed in a version that has spears and Lunge; older ones have neither. */
    public static boolean loaded() {
        ModFileInfo mod = FMLLoader.getLoadingModList().getModFileById("vanillabackport");
        return mod != null && Files.exists(mod.getFile().findResource(UTILS.split("/")));
    }

    public static boolean active() {
        return loaded()
                && !com.kingsandmonsters.item.SpearStab.betterCombatDrivesSpear();
    }

    public static boolean isLunge(Holder<Enchantment> enchantment) {
        return active() && enchantment.unwrapKey().map(key -> key.location().equals(LUNGE)).orElse(false);
    }

    /** Runs that mod's own Lunge, so its conditions, cost, push and sounds are exactly its own. */
    public static void lunge(ServerPlayer player) {
        try {
            Class.forName("com.blackgear.vanillabackport.common.registries.enchantment.EnchantmentUtils")
                    .getMethod("doPostPiercingAttackEffects", ServerLevel.class, LivingEntity.class)
                    .invoke(null, player.serverLevel(), player);
        } catch (ReflectiveOperationException exception) {
            KingsAndMonsters.LOGGER.warn("Could not run Vanilla Backport's Lunge", exception);
        }
    }

    public static void onModifyDefaultComponents(ModifyDefaultComponentsEvent event) {
        if (!active()) {
            return;
        }
        BuiltInRegistries.ITEM.getOptional(BACKPORT_SPEAR).ifPresent(vanilla ->
                event.modify(ModItems.HUNTERS_SPEAR.get(), patch -> copyStab(vanilla, patch)));
    }

    private static void copyStab(Item vanilla, DataComponentPatch.Builder patch) {
        for (TypedDataComponent<?> component : vanilla.components()) {
            ResourceLocation id = BuiltInRegistries.DATA_COMPONENT_TYPE.getKey(component.type());
            if (id != null && STAB_PARTS.contains(id.getPath())) {
                set(patch, component);
            }
        }
    }

    private static <T> void set(DataComponentPatch.Builder patch, TypedDataComponent<T> component) {
        patch.set(component.type(), component.value());
    }
}
