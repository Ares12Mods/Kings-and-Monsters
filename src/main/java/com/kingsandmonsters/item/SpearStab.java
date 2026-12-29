package com.kingsandmonsters.item;

import com.kingsandmonsters.KingsAndMonsters;
import com.kingsandmonsters.ModItems;
import com.kingsandmonsters.compat.backport.SpearBackportCompat;
import com.kingsandmonsters.mixin.LivingEntityAttackTickerAccessor;
import java.util.Comparator;
import java.util.List;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceKey;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.EquipmentSlotGroup;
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
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.event.ItemAttributeModifierEvent;
import net.neoforged.neoforge.event.entity.player.CriticalHitEvent;

/**
 * The Hunter's Spear's own stab: longer reach and Lunge. With Vanilla Backport installed, that mod's
 * spear behaviour is borrowed instead. Better Combat only gets the spear if the config says so,
 * and then only Lunge is added here.
 */
public final class SpearStab {
    public static final ResourceKey<Enchantment> LUNGE = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.fromNamespaceAndPath(KingsAndMonsters.MODID, "lunge"));
    private static final ResourceKey<Enchantment> BACKPORT_LUNGE = ResourceKey.create(Registries.ENCHANTMENT,
            ResourceLocation.withDefaultNamespace("lunge"));
    private static final String LAST_LUNGE = KingsAndMonsters.MODID + ":last_lunge";
    private static final ResourceLocation REACH_ID =
            ResourceLocation.fromNamespaceAndPath(KingsAndMonsters.MODID, "hunters_spear_reach");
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

    /** Whether the Hunter's Spear uses this class's stab, or leaves it to Better Combat or Vanilla Backport. */
    public static boolean active() {
        return !betterCombatDrivesSpear() && !com.kingsandmonsters.compat.backport.SpearBackportCompat.loaded();
    }

    private static boolean betterCombat() {
        return ModList.get().isLoaded("bettercombat");
    }

    /** Vanilla Backport's Lunge when it is installed, so there is only ever one Lunge in a pack. */
    private static ResourceKey<Enchantment> lungeKey() {
        return com.kingsandmonsters.compat.backport.SpearBackportCompat.loaded() ? BACKPORT_LUNGE : LUNGE;
    }

    public static boolean isSpear(ItemStack stack) {
        return stack.is(ModItems.HUNTERS_SPEAR.get());
    }

    public static boolean isLunge(Holder<Enchantment> enchantment) {
        return (active() || betterCombatDrivesSpear()) && enchantment.is(lungeKey());
    }

    public static int lungeLevel(Player player, ItemStack stack) {
        return player.level().registryAccess().registryOrThrow(Registries.ENCHANTMENT).getHolder(lungeKey())
                .map(stack::getEnchantmentLevel).orElse(0);
    }

    public static void onItemAttributes(ItemAttributeModifierEvent event) {
        if (active() && isSpear(event.getItemStack())) {
            event.addModifier(Attributes.ENTITY_INTERACTION_RANGE,
                    new AttributeModifier(REACH_ID, REACH_BONUS, AttributeModifier.Operation.ADD_VALUE),
                    EquipmentSlotGroup.MAINHAND);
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

    /**
     * Whether Better Combat swings this and Lunge has to be set off for it: the Hunter's Spear when
     * handed over, and anything carrying Vanilla Backport's
     * Lunge, since Better Combat's attacks never set off that mod's own.
     */
    public static boolean lungesWithBetterCombat(Player player, ItemStack stack) {
        return betterCombatDrivesSpear() && (isSpear(stack)
                || (com.kingsandmonsters.compat.backport.SpearBackportCompat.loaded() && lungeLevel(player, stack) > 0));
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
        if (com.kingsandmonsters.compat.backport.SpearBackportCompat.loaded()) {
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
            double strength = STAB_KNOCKBACK;
            if (player.level() instanceof ServerLevel level) {
                strength += EnchantmentHelper.modifyKnockback(level, player.getMainHandItem(), target,
                        player.damageSources().playerAttack(player), 0.0F) * 0.5;
            }
            target.push(-Math.sin(yaw) * strength, 0.1, Math.cos(yaw) * strength);
        }
        target.hurtMarked = true;
    }

    private static List<Entity> targets(ServerPlayer player) {
        Vec3 eye = player.getEyePosition();
        Vec3 look = player.getLookAngle();
        double reach = player.entityInteractionRange();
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
            event.setCriticalHit(false);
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
        stack.hurtAndBreak(1, player, EquipmentSlot.MAINHAND);
        player.level().playSound(null, player.getX(), player.getY(), player.getZ(),
                SoundEvents.BREEZE_JUMP, player.getSoundSource(), 0.7F, 1.2F);
    }
}
