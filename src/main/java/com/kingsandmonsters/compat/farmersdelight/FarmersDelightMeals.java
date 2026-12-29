package com.kingsandmonsters.compat.farmersdelight;

import com.kingsandmonsters.ModItems;
import net.minecraft.ChatFormatting;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffectUtil;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.living.LivingEntityUseItemEvent;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/**
 * With Farmer's Delight installed, the tribe's dishes give its meal effects. The effects are looked up
 * by name, so without it nothing happens.
 */
public final class FarmersDelightMeals {
    private static final int THREE_MINUTES = 3 * 60 * 20;
    private static final int FIVE_MINUTES = 5 * 60 * 20;

    private FarmersDelightMeals() {
    }

    public static void onEaten(LivingEntityUseItemEvent.Finish event) {
        if (!event.getEntity().level().isClientSide) {
            MobEffectInstance effect = mealEffect(event.getItem());
            if (effect != null) {
                event.getEntity().addEffect(effect);
            }
        }
    }

    public static void onTooltip(ItemTooltipEvent event) {
        MobEffectInstance effect = mealEffect(event.getItemStack());
        if (effect != null) {
            event.getToolTip().add(Component.translatable("potion.withDuration",
                    effect.getEffect().value().getDisplayName(),
                    MobEffectUtil.formatDuration(effect, 1.0F, 20.0F)).withStyle(ChatFormatting.BLUE));
        }
    }

    /** The effect this dish gives, or null for anything else and when Farmer's Delight is absent. */
    public static MobEffectInstance mealEffect(ItemStack stack) {
        if (stack.is(ModItems.BONE_BROTH.get()) || stack.is(ModItems.TOAD_STEW.get())) {
            return effect("comfort", THREE_MINUTES);
        }
        if (stack.is(ModItems.IRONBELLY_STEW.get()) || stack.is(ModItems.HAUNCH_PLATTER_SERVING.get())) {
            return effect("nourishment", FIVE_MINUTES);
        }
        return null;
    }

    private static MobEffectInstance effect(String name, int ticks) {
        Holder<MobEffect> holder = BuiltInRegistries.MOB_EFFECT
                .getHolder(ResourceLocation.fromNamespaceAndPath("farmersdelight", name)).orElse(null);
        return holder == null ? null : new MobEffectInstance(holder, ticks);
    }
}
