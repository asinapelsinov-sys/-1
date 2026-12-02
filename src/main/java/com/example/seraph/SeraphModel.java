package com.example.seraph;

import net.minecraft.client.model.ModelData;
import net.minecraft.client.model.ModelPart;
import net.minecraft.client.model.ModelPartBuilder;
import net.minecraft.client.model.ModelPartData;
import net.minecraft.client.model.ModelTransform;
import net.minecraft.client.model.TexturedModelData;
import net.minecraft.client.render.VertexConsumer;
import net.minecraft.client.util.math.MatrixStack;
import net.minecraft.util.math.MathHelper;

/**
 * Центральное "глаз-ядро" и три пары крыльев (верхние, средние, нижние).
 * Каждое крыло состоит из двух сегментов (плечо + кончик) для плавной анимации.
 */
public class SeraphModel {
    private static final String[] NAMES = {"top", "mid", "bottom"};
    // базовый угол крыла (рад): верхние вверх, средние горизонтально, нижние вниз
    private static final float[] BASE = {-1.15f, -0.12f, 1.2f};
    // угол в сложенном состоянии (при приседании)
    private static final float[] CLOSED = {-1.5f, -1.1f, 1.45f};
    // изгиб кончика крыла
    private static final float[] TIP_BEND = {0.45f, 0.15f, -0.2f};

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart core;
    private final ModelPart[] wings = new ModelPart[6];
    private final ModelPart[] tips = new ModelPart[6];

    public SeraphModel() {
        root = createLayer().createModel();
        body = root.getChild("body");
        core = body.getChild("core");
        for (int i = 0; i < 3; i++) {
            for (int s = 0; s < 2; s++) {
                ModelPart w = body.getChild(NAMES[i] + (s == 0 ? "_r" : "_l"));
                wings[i * 2 + s] = w;
                tips[i * 2 + s] = w.getChild("tip");
            }
        }
    }

    public static TexturedModelData createLayer() {
        ModelData data = new ModelData();
        ModelPartData rootData = data.getRoot();
        ModelPartData bodyData = rootData.addChild("body", ModelPartBuilder.create(), ModelTransform.pivot(0f, 8f, 0f));

        bodyData.addChild("core",
            ModelPartBuilder.create().uv(0, 0).cuboid(-4f, -4f, -2f, 8f, 8f, 4f),
            ModelTransform.pivot(0f, 0f, 0f));

        float[] py = {-2f, 0f, 2f};
        float[] pz = {-1.5f, 0f, 1.5f};
        for (int i = 0; i < 3; i++) {
            for (int s = 0; s < 2; s++) {
                int side = s == 0 ? 1 : -1;
                ModelPartData w = bodyData.addChild(NAMES[i] + (s == 0 ? "_r" : "_l"),
                    ModelPartBuilder.create().mirrored(side < 0).uv(0, 16)
                        .cuboid(side > 0 ? 0f : -16f, -1f, -3f, 16f, 2f, 6f),
                    ModelTransform.pivot(side * 3f, py[i], pz[i]));
                w.addChild("tip",
                    ModelPartBuilder.create().mirrored(side < 0).uv(0, 28)
                        .cuboid(side > 0 ? 0f : -14f, -1f, -2.5f, 14f, 2f, 5f),
                    ModelTransform.pivot(side * 16f, 0f, 0f));
            }
        }
        return TexturedModelData.of(data, 128, 64);
    }

    /**
     * Анимации:
     *  - парение (покачивание вверх-вниз) и спокойные взмахи крыльев в покое;
     *  - более частые/широкие взмахи при ходьбе и в воздухе;
     *  - наклон тела вперёд при движении;
     *  - при приседании крылья складываются;
     *  - центральный глаз следит за направлением взгляда.
     */
    public void setAngles(float age, float limbSpeed, float netHeadYawDeg, float pitchDeg,
                          boolean airborne, boolean sneaking) {
        float flapSpeed = 0.12f + limbSpeed * 0.30f + (airborne ? 0.18f : 0f);
        float amp = 0.10f + limbSpeed * 0.25f + (airborne ? 0.25f : 0f);
        float fold = sneaking ? 0.75f : 0f;

        body.pivotY = 4f + MathHelper.sin(age * 0.09f) * 1.5f; // парение
        body.pitch = limbSpeed * 0.35f;

        core.yaw = netHeadYawDeg * MathHelper.RADIANS_PER_DEGREE;
        core.pitch = pitchDeg * MathHelper.RADIANS_PER_DEGREE * 0.6f;

        for (int i = 0; i < 3; i++) {
            float phase = i * 0.7f;
            float dir = i == 2 ? -1f : 1f;
            float flap = MathHelper.sin(age * flapSpeed + phase) * amp * dir;
            float tipFlap = MathHelper.sin(age * flapSpeed + phase - 0.9f) * amp * 0.8f * dir;

            float a = MathHelper.lerp(fold, BASE[i] + flap, CLOSED[i]);
            float t = MathHelper.lerp(fold, TIP_BEND[i] + tipFlap, 0f);

            for (int s = 0; s < 2; s++) {
                float sign = s == 0 ? 1f : -1f;
                wings[i * 2 + s].roll = a * sign;
                tips[i * 2 + s].roll = t * sign;
            }
        }
    }

    public void render(MatrixStack matrices, VertexConsumer vc, int light, int overlay) {
        root.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
    }
}
