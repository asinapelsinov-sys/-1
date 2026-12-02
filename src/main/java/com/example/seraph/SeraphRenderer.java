package com.example.seraph;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

public final class SeraphRenderer {
    public static final Identifier TEXTURE = new Identifier("seraphmodel", "textures/entity/seraph.png");
    private static SeraphModel model;

    private SeraphRenderer() {}

    public static void render(AbstractClientPlayerEntity p, float tickDelta, MatrixStack matrices,
                              VertexConsumerProvider vcp, int light) {
        if (p.isInvisible()) return;
        if (model == null) model = new SeraphModel();

        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, p.prevBodyYaw, p.bodyYaw);
        float headYaw = MathHelper.lerpAngleDegrees(tickDelta, p.prevHeadYaw, p.headYaw);
        float pitch = MathHelper.lerp(tickDelta, p.prevPitch, p.getPitch());
        float age = p.age + tickDelta;
        float limbSpeed = Math.min(1f, p.limbAnimator.getSpeed(tickDelta));

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - bodyYaw));
        matrices.scale(-1f, -1f, 1f);
        matrices.translate(0f, -1.501f, 0f);

        model.setAngles(age, limbSpeed, headYaw - bodyYaw, pitch, !p.isOnGround(), p.isSneaking());

        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucentCull(TEXTURE));
        model.render(matrices, vc, light, OverlayTexture.DEFAULT_UV);
        matrices.pop();
    }
}
