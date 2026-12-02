package com.example.seraph;

import net.minecraft.client.network.AbstractClientPlayerEntity;
import net.minecraft.client.render.LightmapTextureManager;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;

import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

public final class SeraphRenderer {
    public static final Identifier TEXTURE = new Identifier("seraphmodel", "textures/entity/seraph.png");
    public static final Identifier GLOW = new Identifier("seraphmodel", "textures/entity/seraph_glow.png");

    /** Общий размер модели (1.0 = как раньше). */
    private static final float SCALE = 1.3f;

    private static SeraphModel model;
    private static final Map<UUID, SeraphModel.Anim> STATES = new HashMap<>();

    private SeraphRenderer() {}

    public static void render(AbstractClientPlayerEntity p, float tickDelta, MatrixStack matrices,
                              VertexConsumerProvider vcp, int light) {
        if (p.isInvisible()) return;
        if (model == null) model = new SeraphModel();

        float bodyYaw = MathHelper.lerpAngleDegrees(tickDelta, p.prevBodyYaw, p.bodyYaw);
        float headYaw = MathHelper.lerpAngleDegrees(tickDelta, p.prevHeadYaw, p.headYaw);
        float pitch = MathHelper.lerp(tickDelta, p.prevPitch, p.getPitch());
        float age = p.age + tickDelta;
        float limbSpeed = p.limbAnimator.getSpeed(tickDelta);

        SeraphModel.Anim st = STATES.computeIfAbsent(p.getUuid(), id -> new SeraphModel.Anim());
        st.update(age, limbSpeed, !p.isOnGround(), p.isSneaking());

        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - bodyYaw));
        matrices.scale(-1f, -1f, 1f);
        matrices.translate(0f, -1.501f, 0f);
        // увеличение относительно уровня ног
        matrices.translate(0f, 1.5f, 0f);
        matrices.scale(SCALE, SCALE, SCALE);
        matrices.translate(0f, -1.5f, 0f);

        model.setAngles(age, st, headYaw - bodyYaw, pitch);

        // основной слой: освещение и тени мира
        VertexConsumer vc = vcp.getBuffer(RenderLayer.getEntityTranslucentCull(TEXTURE));
        model.render(matrices, vc, light, OverlayTexture.DEFAULT_UV);

        // светящийся слой: глаза и нимб светятся независимо от освещения
        VertexConsumer glow = vcp.getBuffer(RenderLayer.getEyes(GLOW));
        model.render(matrices, glow, LightmapTextureManager.MAX_LIGHT_COORDINATE, OverlayTexture.DEFAULT_UV);

        matrices.pop();
    }
}
