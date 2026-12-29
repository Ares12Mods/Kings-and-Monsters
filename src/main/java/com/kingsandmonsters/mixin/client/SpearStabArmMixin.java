package com.kingsandmonsters.mixin.client;

import com.kingsandmonsters.client.SpearStabClient;
import com.kingsandmonsters.item.SpearStab;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelPart;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Swaps the overhead swing for a stab when a spear swing should be a stab. */
@Mixin(HumanoidModel.class)
public abstract class SpearStabArmMixin<T extends LivingEntity> {
    @Inject(method = "setupAttackAnimation", at = @At("HEAD"), cancellable = true)
    private void kingsandmonsters$stab(T entity, float ageInTicks, CallbackInfo callback) {
        HumanoidModel<?> model = (HumanoidModel<?>) (Object) this;
        if (entity instanceof Player holder && !SpearStab.betterCombatDrivesSpear()) {
            kingsandmonsters$hold(model, holder, InteractionHand.MAIN_HAND);
            kingsandmonsters$hold(model, holder, InteractionHand.OFF_HAND);
        }
        float swing = model.attackTime;
        if (swing <= 0.0F || !(entity instanceof Player player)
                || !SpearStab.showsStab(player, entity.getItemInHand(entity.swingingArm))) {
            return;
        }
        HumanoidArm side = entity.swingingArm == InteractionHand.MAIN_HAND
                ? entity.getMainArm() : entity.getMainArm().getOpposite();
        ModelPart arm = side == HumanoidArm.RIGHT ? model.rightArm : model.leftArm;
        arm.xRot += SpearStabClient.armPitch(swing);
        callback.cancel();
    }

    /**
     * The raised, ready hold of a vanilla spear, following the head. With Vanilla Backport installed
     * the spears item tag gets the same hold from that mod instead. The stab is added on top, so the
     * arm ends where it began.
     */
    @Unique
    private static void kingsandmonsters$hold(HumanoidModel<?> model, Player player, InteractionHand hand) {
        boolean throwing = player.isUsingItem() && player.getUsedItemHand() == hand;
        if (!SpearStab.isSpear(player.getItemInHand(hand)) || (!throwing && !SpearStab.active())) {
            return;
        }
        HumanoidArm side = hand == InteractionHand.MAIN_HAND ? player.getMainArm() : player.getMainArm().getOpposite();
        boolean right = side == HumanoidArm.RIGHT;
        ModelPart arm = right ? model.rightArm : model.leftArm;
        if (throwing) {
            // The tag's ready hold would otherwise replace the raised wind-up of a throw.
            arm.xRot = -Mth.PI;
            arm.yRot = 0.0F;
            return;
        }
        float pitch = -Mth.HALF_PI + model.head.xRot + 0.8F;
        if (player.isFallFlying() || model.swimAmount > 0.0F) {
            pitch -= 55.0F * Mth.DEG_TO_RAD;
        }
        arm.yRot = Mth.clamp((right ? -0.1F : 0.1F) + model.head.yRot, -60.0F * Mth.DEG_TO_RAD, 60.0F * Mth.DEG_TO_RAD);
        arm.xRot = Mth.clamp(pitch, -120.0F * Mth.DEG_TO_RAD, 30.0F * Mth.DEG_TO_RAD);
    }
}
