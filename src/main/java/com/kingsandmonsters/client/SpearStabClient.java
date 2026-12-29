package com.kingsandmonsters.client;

import com.kingsandmonsters.ModItems;
import com.kingsandmonsters.item.SpearStab;
import com.kingsandmonsters.network.SpearStabPayload;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.extensions.common.IClientItemExtensions;
import net.neoforged.neoforge.client.extensions.common.RegisterClientExtensionsEvent;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The stab the player sees, and asking the server for a lunge. The spear's motion and hold are based
 * on Vanilla Backport's spears by BlackGear, as is the Lunge in SpearStab: https://github.com/ItsBlackGear/VanillaBackport
 */
public final class SpearStabClient {
    private static boolean attackWasDown;

    private SpearStabClient() {
    }

    private static final float ITEM_DRIVE = 0.38F;

    /* The stab runs in three parts over the swing, timed like a vanilla spear: a short gather,
     * a fast drive, and a long eased return that ends exactly at rest. */
    private static float part(float swing, float from, float to) {
        return Mth.clamp((swing - from) / (to - from), 0.0F, 1.0F);
    }

    private static float gather(float swing) {
        return (1.0F - Mth.cos(Mth.PI * part(swing, 0.0F, 0.05F))) / 2.0F;
    }

    private static float recover(float swing) {
        float x = part(swing, 0.4F, 1.0F);
        if (x <= 0.0F || x >= 1.0F) {
            return x;
        }
        return (float) (x < 0.5F ? Math.pow(2.0, 20.0 * x - 10.0) / 2.0 : (2.0 - Math.pow(2.0, 10.0 - 20.0 * x)) / 2.0);
    }

    /** Third-person arm pitch to add, in radians. */
    public static float armPitch(float swing) {
        float drive = part(swing, 0.05F, 0.2F);
        return (90.0F * gather(swing) - 120.0F * drive * drive + 30.0F * recover(swing)) * Mth.DEG_TO_RAD;
    }

    /** Slides the third-person spear forward out of the hand and back again. */
    public static void slideHeldSpear(PoseStack pose, float swing) {
        float drive = part(swing, 0.05F, 0.2F);
        pose.translate(0.0F, ITEM_DRIVE * (drive * drive - recover(swing)), 0.0F);
    }

    /** Tips the third-person spear level with the thrusting arm and slides it forward. */
    public static void poseHeldSpear(PoseStack pose, float swing) {
        float drive = part(swing, 0.05F, 0.2F);
        float out = drive * drive - recover(swing);
        pose.rotateAround(Axis.XN.rotationDegrees(70.0F * out), 0.0F, -0.125F, 0.125F);
        slideHeldSpear(pose, swing);
    }

    private static void poseFirstPerson(PoseStack pose, int side, float swing) {
        float gather = gather(swing);
        float x = part(swing, 0.05F, 0.2F) - 1.0F;
        float drive = 1.0F + 2.70158F * x * x * x + 1.70158F * x * x;
        float recover = recover(swing);
        pose.translate(side * 0.1F * (gather - drive), -0.075F * (gather - recover), 0.65F * (gather - drive));
        pose.mulPose(Axis.XP.rotationDegrees(-70.0F * (gather - recover)));
        pose.translate(0.0F, 0.0F, -0.25F * (recover - drive));
    }

    public static void registerExtensions(RegisterClientExtensionsEvent event) {
        IClientItemExtensions stab = new IClientItemExtensions() {
            @Override
            public boolean applyForgeHandTransform(PoseStack pose, LocalPlayer player, HumanoidArm arm,
                    ItemStack stack, float partialTick, float equip, float swing) {
                if (swing <= 0.0F || player.isUsingItem() || !SpearStab.showsStab(player, stack)) {
                    return false;
                }
                int side = arm == HumanoidArm.RIGHT ? 1 : -1;
                pose.translate(side * 0.56F, -0.52F - 0.6F * equip, -0.72F);
                poseFirstPerson(pose, side, swing);
                return true;
            }
        };
        event.registerItem(stab, ModItems.HUNTERS_SPEAR.get());
    }

    /** The spear replaces the ordinary left click: it stabs, and it never mines. */
    public static void onAttackKey(InputEvent.InteractionKeyMappingTriggered event) {
        LocalPlayer player = Minecraft.getInstance().player;
        if (!event.isAttack() || player == null || !SpearStab.active()
                || !SpearStab.isSpear(player.getMainHandItem())) {
            return;
        }
        event.setCanceled(true);
        event.setSwingHand(false);
        // A held button keeps firing while aimed at a block, so only a fresh press counts.
        if (!attackWasDown && player.getAttackStrengthScale(0.5F) >= 0.9F) {
            PacketDistributor.sendToServer(new SpearStabPayload());
            player.swing(InteractionHand.MAIN_HAND);
            player.resetAttackStrengthTicker();
        }
    }

    public static void onClientTick(ClientTickEvent.Post event) {
        attackWasDown = Minecraft.getInstance().options.keyAttack.isDown();
    }
}
