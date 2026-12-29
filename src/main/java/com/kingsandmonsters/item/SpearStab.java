package com.kingsandmonsters.item;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.ModItems;
import com.kingsandmonsters.mixin.LivingEntityAttackTickerAccessor;
import java.util.Comparator;
import java.util.List;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.ai.attributes.AttributeModifier;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.EnchantmentHelper;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraftforge.fml.ModList;
import net.minecraftforge.common.ForgeMod;
import com.kingsandmonsters.enchantment.ModEnchantments;
import com.kingsandmonsters.compat.backport.SpearBackportCompat;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraftforge.event.ItemAttributeModifierEvent;
import net.minecraftforge.event.entity.player.CriticalHitEvent;

/**
 * The Hunter's Spear's own stab: longer reach and Lunge. Better Combat only gets the spear if the config says so,
 * and then only Lunge is added here.
 */
public final class SpearStab {
    private static final String LAST_LUNGE = KingsAndMonsters.MODID + ":last_lunge";
    private static final java.util.UUID REACH_ID = java.util.UUID.fromString("6b1c2f0e-3a57-4a2e-9d0c-2f6f0a8b9c31");
    private static final double REACH_BONUS = 1.5;
    private static final double PUSH_PER_LEVEL = 0.458;
    private static final float EXHAUSTION_PER_LEVEL = 4.0F;
    private static final int MINIMUM_FOOD = 7;
    private static final double MINIMUM_REACH = 2.0;
    private static final double HIT_MARGIN = 0.125;
    private static final float STAB_KNOCKBACK = 0.4F;

    private SpearStab() {
    }

    /** Whether the config has handed the Hunter's Spear to Better Combat. */
    public static boolean betterCombatDrivesSpear() {
        return betterCombat() && com.kingsandmonsters.Config.betterCombatSpear();
    }

    /** Whether the Hunter's Spear uses this class's stab, or leaves it to Better Combat. */
    public static boolean active() {
        return !betterCombatDrivesSpear();
    }

    private static boolean betterCombat() {
        return ModList.get().isLoaded("bettercombat");
    }

    public static boolean isSpear(ItemStack stack) {
        return stack.is(ModItems.HUNTERS_SPEAR.get());
    }

    public static boolean isLunge(Enchantment enchantment) {
        return (active() || betterCombatDrivesSpear()) && enchantment == lungeEnchantment();
    }

    /** Vanilla Backport's Lunge when it is installed, so there is only ever one Lunge in a pack. */
    public static Enchantment lungeEnchantment() {
        return SpearBackportCompat.loaded() ? SpearBackportCompat.lungeEnchantment() : ModEnchantments.LUNGE.get();
    }

    public static int lungeLevel(Player player, ItemStack stack) {
        Enchantment lunge = lungeEnchantment();
        return lunge == null ? 0 : stack.getEnchantmentLevel(lunge);
    }

    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        if (event.getSlotType() == EquipmentSlot.MAINHAND && active() && isSpear(event.getItemStack())) {
            event.addModifier(ForgeMod.ENTITY_REACH.get(), new AttributeModifier(REACH_ID, "hunters_spear_reach",
                    REACH_BONUS, AttributeModifier.Operation.ADDITION));
        }
    }

    /**
     * Server side of a stab: everything in line between the near and far reach is hit, then Lunge
     * fires whether or not anything was. The client only asks; it is all checked again here.
     */
    public static void stab(ServerPlayer player) {
        if (betterCombatDrivesSpear()) {
            lungeAlone(player);
            return;
        }
        if (!active() || !isSpear(player.getMainHandItem()) || player.isSpectator()
                || player.getAttackStrengthScale(0.5F) < 0.9F) {
            return;
        }
        LivingEntityAttackTickerAccessor ticker = (LivingEntityAttackTickerAccessor) player;
        int charge = ticker.kingsandmonsters$getAttackStrengthTicker();
        for (Entity target : targets(player)) {
            // Each thing run through takes the full blow, not what is left after the first.
            ticker.kingsandmonsters$setAttackStrengthTicker(charge);
            float health = healthOf(target);
            player.attack(target);
            shove(player, target, health);
        }
        player.resetAttackStrengthTicker();
        player.swing(InteractionHand.MAIN_HAND);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.PLAYER_ATTACK_STRONG, player.getSoundSource(), 1.0F, 1.2F);
        anyLunge(player);
    }

    /** Whether Better Combat swings this and Lunge has to be set off for it. */
    public static boolean lungesWithBetterCombat(Player player, ItemStack stack) {
        return betterCombatDrivesSpear() && (isSpear(stack)
                || (SpearBackportCompat.loaded() && lungeLevel(player, stack) > 0));
    }

    /**
     * Whether a swing of this should be drawn as the spear stab.
     */
    public static boolean showsStab(Player player, ItemStack stack) {
        return isSpear(stack) && active();
    }

    /** Better Combat has already stabbed; this only lunges, no faster than the weapon can attack. */
    private static void lungeAlone(ServerPlayer player) {
        if (player.isSpectator() || !lungesWithBetterCombat(player, player.getMainHandItem())) {
            return;
        }
        long now = player.level().getGameTime();
        CompoundTag data = player.getPersistentData();
        long since = now - data.getLong(LAST_LUNGE);
        if (data.contains(LAST_LUNGE) && since >= 0 && since < player.getCurrentItemAttackStrengthDelay() * 0.8F) {
            return;
        }
        data.putLong(LAST_LUNGE, now);
        anyLunge(player);
    }

    private static void anyLunge(ServerPlayer player) {
        if (SpearBackportCompat.loaded()) {
            SpearBackportCompat.lunge(player);
        } else {
            lunge(player);
        }
    }

    private static float healthOf(Entity target) {
        return target instanceof LivingEntity living ? living.getHealth() + living.getAbsorptionAmount() : 0.0F;
    }

    /**
     * The shove a vanilla stab adds on top of the hit. Things that cannot be hurt by it, like primed
     * TNT or a boat, are pushed all the same; a creature is only pushed if the stab landed.
     */
    private static void shove(ServerPlayer player, Entity target, float healthBefore) {
        double yaw = player.getYRot() * Mth.DEG_TO_RAD;
        if (target instanceof LivingEntity living) {
            if (healthOf(living) >= healthBefore) {
                return;
            }
            living.knockback(STAB_KNOCKBACK, Math.sin(yaw), -Math.cos(yaw));
        } else {
            double strength = STAB_KNOCKBACK + EnchantmentHelper.getKnockbackBonus(player) * 0.5;
            target.push(-Math.sin(yaw) * strength, 0.1, Math.cos(yaw) * strength);
        }
        target.hurtMarked = true;
    }

    private static List<Entity> targets(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double reach = player.getEntityReach();
        Vec3 end = eye.add(look.scale(reach));
        BlockHitResult wall = player.level().clip(new ClipContext(eye, end, ClipContext.Block.COLLIDER,
                ClipContext.Fluid.NONE, player));
        if (wall.getType() != HitResult.Type.MISS) {
            end = wall.getLocation();
        }
        Vec3 stop = end;
        return player.level().getEntities(player, new AABB(eye, stop).inflate(1.0),
                        target -> target.isAttackable() && target.isPickable() && target != player.getVehicle())
                .stream()
                .filter(target -> {
                    AABB box = target.getBoundingBox().inflate(HIT_MARGIN);
                    Vec3 hit = box.contains(eye) ? eye : box.clip(eye, stop).orElse(null);
                    return hit != null && hit.distanceTo(eye) >= MINIMUM_REACH;
                })
                .sorted(Comparator.comparingDouble(target -> target.distanceToSqr(eye)))
                .toList();
    }

    public static void onCriticalHit(CriticalHitEvent event) {
        if (active() && isSpear(event.getEntity().getMainHandItem())) {
            event.setResult(net.minecraftforge.eventbus.api.Event.Result.DENY);
        }
    }

    private static void lunge(ServerPlayer player) {
        ItemStack stack = player.getMainHandItem();
        if (!isSpear(stack) || player.isPassenger() || player.isFallFlying() || player.getAbilities().flying
                || (!player.isCreative() && player.getFoodData().getFoodLevel() < MINIMUM_FOOD)) {
            return;
        }
        int level = lungeLevel(player, stack);
        if (level <= 0) {
            return;
        }
        Vec3 look = player.getLookAngle();
        double push = PUSH_PER_LEVEL * level;
        player.setDeltaMovement(player.getDeltaMovement().add(look.x * push, 0.0, look.z * push));
        player.hurtMarked = true;
        player.causeFoodExhaustion(EXHAUSTION_PER_LEVEL * level);
        stack.hurtAndBreak(1, player, broken -> broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.ENDER_DRAGON_FLAP, player.getSoundSource(), 0.5F, 1.7F);
    }
}
