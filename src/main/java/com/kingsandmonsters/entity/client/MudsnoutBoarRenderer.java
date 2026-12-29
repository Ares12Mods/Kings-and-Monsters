package com.kingsandmonsters.entity.client;

import com.kingsandmonsters.entity.MudsnoutBoar;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.RenderType;
import software.bernie.geckolib.cache.object.GeoBone;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class MudsnoutBoarRenderer extends GeoEntityRenderer<MudsnoutBoar> {
    public MudsnoutBoarRenderer(EntityRendererProvider.Context context) {
        super(context, new MudsnoutBoarModel());
        shadowRadius = 1.0F;
    }

    @Override
    public void render(MudsnoutBoar boar, float entityYaw, float partialTick, PoseStack poseStack,
                       MultiBufferSource bufferSource, int packedLight) {
        // A snoutlet's shadow is a fraction of an adult's.
        shadowRadius = boar.isBaby() ? 0.4F : 1.0F;
        BoarFootSteps.update(boar, partialTick);
        super.render(boar, entityYaw, partialTick, poseStack, bufferSource, packedLight);
    }

    // The hooves and body are shifted on the way to the screen, so the bones the animations drive stay as they are.
    @Override
    public void renderRecursively(PoseStack poseStack, MudsnoutBoar boar, GeoBone bone, RenderType renderType,
                                  MultiBufferSource bufferSource, VertexConsumer buffer, boolean isReRender,
                                  float partialTick, int packedLight, int packedOverlay, float red, float green,
                                  float blue, float alpha) {
        BoarFootSteps.Pose pose = BoarFootSteps.pose(boar);
        boolean body = bone.getName().equals("body");
        poseStack.pushPose();
        if (body) {
            poseStack.translate(0.0F, pose.body(), 0.0F);
            // Tip about the body bone's own pivot.
            poseStack.translate(bone.getPivotX() / 16.0F, bone.getPivotY() / 16.0F, bone.getPivotZ() / 16.0F);
            poseStack.mulPose(Axis.XP.rotation(pose.pitch()));
            poseStack.translate(-bone.getPivotX() / 16.0F, -bone.getPivotY() / 16.0F, -bone.getPivotZ() / 16.0F);
        } else {
            poseStack.translate(0.0F, pose.leg(bone.getName()), 0.0F);
        }
        super.renderRecursively(poseStack, boar, bone, renderType, bufferSource, buffer, isReRender, partialTick,
                packedLight, packedOverlay, red, green, blue, alpha);
        poseStack.popPose();
    }
}
