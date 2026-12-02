package com.example.seraph;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.OverlayTexture;
import net.minecraft.client.render.RenderLayer;
import net.minecraft.client.render.VertexConsumerProvider;
import net.minecraft.client.render.entity.EntityRenderer;
import net.minecraft.client.render.entity.EntityRendererFactory;
import net.minecraft.client.render.entity.model.EntityModelLayers;
import net.minecraft.client.render.entity.model.PlayerEntityModel;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.entity.LivingEntity;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.RotationAxis;

/** Деревянный крест и абсолютно чёрная модель игрока с раскинутыми руками. */
public class CrossRenderer extends EntityRenderer<CrossEntity> {
    private static final Identifier BLACK = new Identifier("seraphmodel", "textures/entity/black.png");
    private static final Identifier WOOD = new Identifier("seraphmodel", "textures/entity/cross.png");

    private final PlayerEntityModel<LivingEntity> figure;
    private final ModelPart cross;

    public CrossRenderer(EntityRendererFactory.Context ctx) {
        super(ctx);
        this.figure = new PlayerEntityModel<>(ctx.getPart(EntityModelLayers.PLAYER), false);
        this.cross = crossLayer().createModel();
        this.shadowRadius = 0.6f;
    }

    private static TexturedModelData crossLayer() {
        ModelData data = new ModelData();
        ModelPartData root = data.getRoot();
        // вертикальная балка: от макушки вверх и до земли (с заглублением)
        root.addChild("vertical",
            ModelPartBuilder.create().uv(0, 0).cuboid(-3f, -14f, 2f, 6f, 67f, 4f),
            ModelTransform.pivot(0f, 0f, 0f));
        // перекладина на уровне плеч (чуть толще по z, чтобы грани не мерцали)
        root.addChild("horizontal",
            ModelPartBuilder.create().uv(0, 72).cuboid(-22f, -1f, 1.8f, 44f, 6f, 4.4f),
            ModelTransform.pivot(0f, 0f, 0f));
        return TexturedModelData.of(data, 128, 128);
    }

    private void pose() {
        figure.head.pitch = 0.45f;   // голова опущена
        figure.head.yaw = 0f;
        figure.head.roll = 0.12f;
        figure.body.pitch = 0f;
        figure.rightArm.pitch = 0f;
        figure.leftArm.pitch = 0f;
        figure.rightArm.yaw = 0f;
        figure.leftArm.yaw = 0f;
        figure.rightArm.roll = 1.45f;   // руки раскинуты в стороны
        figure.leftArm.roll = -1.45f;
        figure.rightLeg.pitch = 0f;
        figure.leftLeg.pitch = 0f;
        figure.rightLeg.roll = -0.06f;  // ноги сведены
        figure.leftLeg.roll = 0.06f;

        figure.hat.copyTransform(figure.head);
        figure.jacket.copyTransform(figure.body);
        figure.rightSleeve.copyTransform(figure.rightArm);
        figure.leftSleeve.copyTransform(figure.leftArm);
        figure.rightPants.copyTransform(figure.rightLeg);
        figure.leftPants.copyTransform(figure.leftLeg);
    }

    @Override
    public void render(CrossEntity entity, float yaw, float tickDelta, MatrixStack matrices,
                       VertexConsumerProvider vcp, int light) {
        matrices.push();
        matrices.multiply(RotationAxis.POSITIVE_Y.rotationDegrees(180f - yaw));
        matrices.scale(-1f, -1f, 1f);
        matrices.translate(0f, -1.501f, 0f);
        matrices.translate(0f, -19f / 16f, 0f); // фигура приподнята над землёй, балка уходит в землю

        cross.render(matrices, vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(WOOD)),
            light, OverlayTexture.DEFAULT_UV, 1f, 1f, 1f, 1f);

        pose();
        figure.render(matrices, vcp.getBuffer(RenderLayer.getEntityCutoutNoCull(BLACK)),
            light, OverlayTexture.DEFAULT_UV, 1f, 1f, 1f, 1f);

        matrices.pop();
        super.render(entity, yaw, tickDelta, matrices, vcp, light);
    }

    @Override
    public Identifier getTexture(CrossEntity entity) {
        return BLACK;
    }
}
