package com.kingsandmonsters.item;

import com.kingsandmonsters.enchantment.ModEnchantmentEffects;
import com.kingsandmonsters.enchantment.ModEnchantments;
import com.kingsandmonsters.entity.OgreSpear;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import com.kingsandmonsters.ModItems;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.UseAnim;
import net.minecraft.world.item.enchantment.Enchantment;
import net.minecraft.world.item.enchantment.Enchantments;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

/** A trident-style charge-and-release weapon backed by the custom OgreSpear projectile. */
public final class HunterSpearItem extends Item {
    private static final int THROW_CHARGE_TICKS = 10;
    private static final int USE_DURATION_TICKS = 72_000;
    private static final float BASE_THROW_DAMAGE = 10.0F;
    private static final float BASE_THROW_SPEED = 2.5F;

    public HunterSpearItem(Properties properties) {
        super(properties);
    }

    @Override
    public boolean isValidRepairItem(ItemStack stack, ItemStack repairCandidate) {
        return repairCandidate.is(ModItems.BOG_IRON_INGOT.get()) || super.isValidRepairItem(stack, repairCandidate);
    }

    /** Each thing a blow lands on costs a point, as with vanilla spears. The stab hits them one by one. */
    @Override
    public boolean hurtEnemy(ItemStack stack, LivingEntity target, LivingEntity attacker) {
        stack.hurtAndBreak(1, attacker, broken -> broken.broadcastBreakEvent(EquipmentSlot.MAINHAND));
        return true;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (stack.getDamageValue() >= stack.getMaxDamage() - 1) {
            return InteractionResultHolder.fail(stack);
        }
        player.startUsingItem(hand);
        return InteractionResultHolder.consume(stack);
    }

    @Override
    public void releaseUsing(ItemStack stack, Level level, LivingEntity user, int timeLeft) {
        if (!(user instanceof Player player) || getUseDuration(stack) - timeLeft < THROW_CHARGE_TICKS) {
            return;
        }

        ItemStack thrownStack = stack.copyWithCount(1);
        ItemUtil.hurt(thrownStack, 1, player, ItemUtil.slotForHand(player.getUsedItemHand()));
        if (!level.isClientSide) {
            int heavyThrowLevel = ModEnchantmentEffects.level(level, thrownStack, ModEnchantments.HEAVY_THROW);
            float speed = ModEnchantmentEffects.heavyThrowSpeed(BASE_THROW_SPEED, heavyThrowLevel);
            float damage = ModEnchantmentEffects.heavyThrowDamage(BASE_THROW_DAMAGE, heavyThrowLevel);
            Vec3 origin = player.getEyePosition().add(player.getLookAngle().scale(0.35));
            OgreSpear.Pickup pickup = ItemUtil.hasInfiniteMaterials(player)
                    ? OgreSpear.Pickup.CREATIVE_ONLY : OgreSpear.Pickup.ALLOWED;
            OgreSpear spear = new OgreSpear(level, player, thrownStack, origin,
                    player.getLookAngle().scale(speed), damage, pickup);
            level.addFreshEntity(spear);
        }

        level.playSound(null, player.getX(), player.getY(), player.getZ(), SoundEvents.TRIDENT_THROW,
                player.getSoundSource(), 1.0F, 1.0F);
        player.awardStat(Stats.ITEM_USED.get(this));
        if (!ItemUtil.hasInfiniteMaterials(player)) {
            stack.shrink(1);
        }
    }

    /** The first-person stab. */
    @Override
    public void initializeClient(java.util.function.Consumer<net.minecraftforge.client.extensions.common.IClientItemExtensions> consumer) {
        consumer.accept(com.kingsandmonsters.client.SpearStabClient.extensions());
    }

    /** Wear from a lunge must not make the spear drop and rise again. */
    @Override
    public boolean shouldCauseReequipAnimation(ItemStack oldStack, ItemStack newStack, boolean slotChanged) {
        return slotChanged || !newStack.is(oldStack.getItem());
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return UseAnim.SPEAR;
    }

    @Override
    public int getUseDuration(ItemStack stack) {
        return USE_DURATION_TICKS;
    }

    @Override
    public int getEnchantmentValue(ItemStack stack) {
        return 15;
    }

    @Override
    public boolean canApplyAtEnchantingTable(ItemStack stack, Enchantment enchantment) {
        return enchantment == Enchantments.UNBREAKING
                || enchantment == Enchantments.MENDING
                || enchantment == Enchantments.LOYALTY
                || enchantment == ModEnchantments.HEAVY_THROW.get()
                || SpearStab.isLunge(enchantment);
    }

}
