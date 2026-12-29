package com.kingsandmonsters.entity.client;

import com.kingsandmonsters.entity.BogToad;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import software.bernie.geckolib.renderer.GeoEntityRenderer;

public final class BogToadRenderer extends GeoEntityRenderer<BogToad> {
    public BogToadRenderer(EntityRendererProvider.Context context) {
        super(context, new BogToadModel());
        this.shadowRadius = 0.55F;
    }

    @Override
    protected void applyRotations(BogToad toad, PoseStack poseStack, float ageInTicks, float rotationYaw,
            float partialTick, float nativeScale) {
        super.applyRotations(toad, poseStack, ageInTicks, rotationYaw, partialTick, nativeScale);
        float tilt = toad.getSwimTilt(partialTick);
        if (Math.abs(tilt) > 0.1F) {
            // Pivot about the middle of the body so the nose and legs swing evenly. The model faces -Z.
            float middle = toad.getBbHeight() * 0.5F;
            poseStack.translate(0.0F, middle, 0.0F);
            poseStack.mulPose(Axis.XP.rotationDegrees(tilt));
            poseStack.translate(0.0F, -middle, 0.0F);
        }
    }
}
