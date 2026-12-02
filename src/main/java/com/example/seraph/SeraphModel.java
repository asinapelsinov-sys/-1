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
 * Серафим: ядро-глаз с розеткой из лепестков, нимб и три пары пышных крыльев.
 * Каждое крыло - веер из перьев (прикрывающие + два слоя маховых), состоит из
 * внутренней части и внешней (внешняя отстаёт по фазе - плавный изгиб при взмахе).
 */
public class SeraphModel {
    private static final String[] NAMES = {"top", "mid", "bottom"};

    // углы крыльев (рад, положительный = вверх): верхние, средние, нижние
    private static final float[] ALPHA = {1.15f, 0.12f, -0.85f};
    private static final float[] CLOSED = {1.5f, 1.2f, -1.45f};   // сложенное (приседание)
    private static final float[] TIP = {0.35f, 0.08f, -0.30f};    // изгиб внешней части крыла

    // типы перьев {длина, ширина}; раскладка в текстуре считается одинаково здесь и в генераторе текстуры
    private static final int[][] TYPES = {
        {9, 4}, {10, 4}, {12, 4}, {6, 3},
        {14, 3}, {16, 3}, {18, 3}, {20, 3}, {22, 3}, {24, 3}
    };
    private static final int[] V = new int[TYPES.length];
    static {
        int v = 16;
        for (int i = 0; i < TYPES.length; i++) {
            V[i] = v;
            v += TYPES[i][1] + 1;
        }
    }

    // {тип, угол в веере, смещение по z}: внутренняя часть крыла (прикрывающие перья + перья с глазами)
    private static final float[][] INNER = {
        {2, 0.38f, -1.00f}, {1, 0.20f, -1.10f}, {2, 0.02f, -1.20f},
        {1, -0.16f, -1.30f}, {2, -0.32f, -1.40f}, {1, -0.46f, -1.50f},
        {0, 0.28f, -2.00f}, {0, -0.12f, -2.10f},   // глаза спереди
        {0, 0.28f, 2.00f}, {0, -0.12f, 2.10f}      // глаза сзади
    };
    // внешняя часть: слой A (спереди) и слой B (сзади, короче, со сдвигом углов) - пышность
    private static final float[][] OUTER = {
        {4, 0.30f, 0.0f}, {5, 0.19f, 0.1f}, {7, 0.08f, 0.2f},
        {9, -0.03f, 0.3f}, {8, -0.14f, 0.4f}, {6, -0.26f, 0.5f},
        {4, 0.25f, 1.0f}, {5, 0.14f, 1.1f}, {6, 0.03f, 1.2f},
        {8, -0.08f, 1.3f}, {7, -0.20f, 1.4f}, {5, -0.31f, 1.5f}
    };

    private final ModelPart root;
    private final ModelPart body;
    private final ModelPart core;
    private final ModelPart ruffFront;
    private final ModelPart ruffBack;
    private final ModelPart haloRing;
    private final ModelPart[] wings = new ModelPart[6];
    private final ModelPart[] outers = new ModelPart[6];

    public SeraphModel() {
        root = createLayer().createModel();
        body = root.getChild("body");
        core = body.getChild("core");
        ruffFront = body.getChild("ruff_f");
        ruffBack = body.getChild("ruff_b");
        haloRing = body.getChild("halo").getChild("ring");
        for (int i = 0; i < 3; i++) {
            for (int s = 0; s < 2; s++) {
                ModelPart w = body.getChild(NAMES[i] + (s == 0 ? "_r" : "_l"));
                wings[i * 2 + s] = w;
                outers[i * 2 + s] = w.getChild("outer");
            }
        }
    }

    /** Перо: плоская пластина в плоскости XY (крыло смотрит на зрителя), веером вокруг оси Z. */
    private static void feather(ModelPartData parent, String name, int type, int side, float z, float alpha) {
        int len = TYPES[type][0];
        int w = TYPES[type][1];
        ModelPartBuilder b = ModelPartBuilder.create().mirrored(side < 0).uv(0, V[type])
            .cuboid(side > 0 ? 0f : -len, -w / 2f, -0.5f, len, w, 1f);
        parent.addChild(name, b, ModelTransform.of(0f, 0f, z, 0f, 0f, -alpha * side));
    }

    private static void petal(ModelPartData parent, String name, float roll, float z) {
        parent.addChild(name,
            ModelPartBuilder.create().uv(0, V[3]).cuboid(3f, -1.5f, -0.5f, 6f, 3f, 1f),
            ModelTransform.of(0f, 0f, z, 0f, 0f, roll));
    }

    public static TexturedModelData createLayer() {
        ModelData data = new ModelData();
        ModelPartData rootData = data.getRoot();
        ModelPartData bodyData = rootData.addChild("body", ModelPartBuilder.create(), ModelTransform.pivot(0f, 0f, 0f));

        // ядро с глазом
        bodyData.addChild("core",
            ModelPartBuilder.create().uv(0, 0).cuboid(-4f, -4f, -2f, 8f, 8f, 4f),
            ModelTransform.pivot(0f, 0f, 0f));

        // розетка из лепестков вокруг глаза (спереди и сзади), медленно вращается
        ModelPartData ruffF = bodyData.addChild("ruff_f", ModelPartBuilder.create(), ModelTransform.pivot(0f, 0f, 0f));
        ModelPartData ruffB = bodyData.addChild("ruff_b", ModelPartBuilder.create(), ModelTransform.pivot(0f, 0f, 0f));
        int n = 10;
        float step = (float) (Math.PI * 2.0 / n);
        for (int k = 0; k < n; k++) {
            float a = k * step;
            petal(ruffF, "a" + k, a, -2.7f);
            petal(ruffF, "b" + k, a + step / 2f, -2.2f);
            petal(ruffB, "a" + k, a, 2.7f);
            petal(ruffB, "b" + k, a + step / 2f, 2.2f);
        }

        // нимб: наклонённое кольцо из 8 звеньев (светится)
        ModelPartData halo = bodyData.addChild("halo", ModelPartBuilder.create(),
            ModelTransform.of(0f, -13f, 0f, 0.5f, 0f, 0f));
        ModelPartData ring = halo.addChild("ring", ModelPartBuilder.create(), ModelTransform.pivot(0f, 0f, 0f));
        for (int k = 0; k < 8; k++) {
            float phi = k * (float) (Math.PI / 4.0);
            ring.addChild("s" + k,
                ModelPartBuilder.create().uv(0, 60).cuboid(-2.5f, -0.5f, -0.5f, 5f, 1f, 1f),
                ModelTransform.of(6.5f * (float) Math.cos(phi), 0f, 6.5f * (float) Math.sin(phi),
                    0f, -(phi + (float) (Math.PI / 2.0)), 0f));
        }

        // три пары крыльев
        float[] px = {3f, 4f, 3f};
        float[] py = {-3f, 0f, 3f};
        float[] pz = {-2.5f, 0f, 2.5f};
        for (int i = 0; i < 3; i++) {
            for (int s = 0; s < 2; s++) {
                int side = s == 0 ? 1 : -1;
                ModelPartData wing = bodyData.addChild(NAMES[i] + (s == 0 ? "_r" : "_l"),
                    ModelPartBuilder.create(), ModelTransform.pivot(side * px[i], py[i], pz[i]));
                for (int k = 0; k < INNER.length; k++) {
                    feather(wing, "c" + k, (int) INNER[k][0], side, INNER[k][2], INNER[k][1]);
                }
                ModelPartData outer = wing.addChild("outer", ModelPartBuilder.create(),
                    ModelTransform.pivot(side * 7f, 0f, 0f));
                for (int k = 0; k < OUTER.length; k++) {
                    feather(outer, "f" + k, (int) OUTER[k][0], side, OUTER[k][2], OUTER[k][1]);
                }
            }
        }
        return TexturedModelData.of(data, 128, 64);
    }

    /** Сглаженное состояние анимации игрока (у каждого игрока своё). */
    public static final class Anim {
        private float lastAge = Float.NaN;
        float phase;  // фаза взмаха: накапливается (интегрируется), поэтому нет рывков при смене скорости
        float speed;  // сглаженная скорость ходьбы 0..1
        float air;    // сглаженный "в воздухе" 0..1
        float fold;   // сглаженное "сложить крылья" 0..1

        public void update(float age, float targetSpeed, boolean airborne, boolean sneaking) {
            float dt = Float.isNaN(lastAge) ? 0f : age - lastAge;
            lastAge = age;
            if (dt < 0f || dt > 5f) dt = 0f;

            speed = approach(speed, Math.min(1f, targetSpeed), dt, 0.06f);
            air = approach(air, airborne ? 1f : 0f, dt, 0.12f);
            fold = approach(fold, sneaking ? 1f : 0f, dt, 0.15f);
            phase += dt * (0.09f + speed * 0.07f + air * 0.10f);
        }

        private static float approach(float cur, float target, float dt, float rate) {
            return cur + (target - cur) * (1f - (float) Math.exp(-rate * dt));
        }
    }

    public void setAngles(float age, Anim st, float netHeadYawDeg, float pitchDeg) {
        float amp = 0.07f + st.speed * 0.10f + st.air * 0.16f;

        body.pivotY = -1f + MathHelper.sin(age * 0.08f) * 1.6f;   // парение
        body.pitch = st.speed * 0.22f + st.air * 0.10f;           // наклон при движении

        core.yaw = netHeadYawDeg * MathHelper.RADIANS_PER_DEGREE;
        core.pitch = pitchDeg * MathHelper.RADIANS_PER_DEGREE * 0.6f;

        ruffFront.roll = age * 0.02f;
        ruffBack.roll = -age * 0.02f;
        haloRing.yaw = age * 0.03f;

        for (int i = 0; i < 3; i++) {
            float phase = st.phase + i * 0.7f;
            float dir = i == 2 ? -1f : 1f;
            float mul = i == 1 ? 1.3f : 1f;
            float flap = MathHelper.sin(phase) * amp * mul * dir;
            float lag = MathHelper.sin(phase - 0.9f) * amp * 0.9f * mul * dir;

            float a = MathHelper.lerp(st.fold, ALPHA[i] + flap, CLOSED[i]);
            float t = MathHelper.lerp(st.fold, TIP[i] + lag, 0f);

            for (int s = 0; s < 2; s++) {
                float sign = s == 0 ? 1f : -1f;
                wings[i * 2 + s].roll = -a * sign;
                outers[i * 2 + s].roll = -t * sign;
            }
        }
    }

    public void render(MatrixStack matrices, VertexConsumer vc, int light, int overlay) {
        root.render(matrices, vc, light, overlay, 1f, 1f, 1f, 1f);
    }
}
