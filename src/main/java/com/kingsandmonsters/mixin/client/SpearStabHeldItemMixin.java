package com.kingsandmonsters.mixin.client;

import com.kingsandmonsters.client.SpearStabClient;
import com.kingsandmonsters.item.SpearStab;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.layers.ItemInHandLayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Moves the third-person spear itself along with the stab. */
@Mixin(ItemInHandLayer.class)
public abstract class SpearStabHeldItemMixin {
    @Inject(method = "renderArmWithItem", at = @At(value = "INVOKE", target =
            "Lnet/minecraft/client/renderer/ItemInHandRenderer;renderItem(Lnet/minecraft/world/entity/LivingEntity;Lnet/minecraft/world/item/ItemStack;Lnet/minecraft/world/item/ItemDisplayContext;ZLcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource;I)V"))
    private void kingsandmonsters$stab(LivingEntity entity, ItemStack stack, ItemDisplayContext context,
            HumanoidArm arm, PoseStack pose, MultiBufferSource buffers, int light, CallbackInfo callback) {
        if (!(entity instanceof Player player)) {
            return;
        }
        boolean ours = SpearStab.showsStab(player, stack);
        // Vanilla Backport tips the spear itself; its slide comes from a part this spear leaves off.
        boolean slideOnly = !ours && SpearStab.isSpear(stack)
                && com.kingsandmonsters.compat.backport.SpearBackportCompat.loaded()
                && !SpearStab.betterCombatDrivesSpear();
        if (!ours && !slideOnly) {
            return;
        }
        float swing = player.getAttackAnim(net.minecraft.client.Minecraft.getInstance()
                .getTimer().getGameTimeDeltaPartialTick(false));
        HumanoidArm swinging = player.swingingArm == InteractionHand.OFF_HAND
                ? player.getMainArm().getOpposite() : player.getMainArm();
        if (swing > 0.0F && arm == swinging) {
            if (ours) {
                SpearStabClient.poseHeldSpear(pose, swing);
            } else {
                SpearStabClient.slideHeldSpear(pose, swing);
            }
        }
    }
}
