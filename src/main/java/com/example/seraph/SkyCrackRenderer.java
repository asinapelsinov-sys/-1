package com.example.seraph;

import com.mojang.blaze3d.systems.RenderSystem;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.render.BufferBuilder;
import net.minecraft.client.render.Camera;
import net.minecraft.client.render.CameraSubmersionType;
import net.minecraft.client.render.GameRenderer;
import net.minecraft.client.render.Tessellator;
import net.minecraft.client.render.VertexFormat;
import net.minecraft.client.render.VertexFormats;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.RotationAxis;
import net.minecraft.util.math.Vec3d;
import net.minecraft.world.World;
import org.joml.Matrix4f;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/**
 * Рисует светящиеся трещины на небесной сфере (растут от центра, ветвятся).
 * Вызывается из миксина в конце WorldRenderer.renderSky - то есть ДО отрисовки блоков,
 * поэтому земля, горы, деревья и постройки закрывают трещины как обычное небо.
 */
public final class SkyCrackRenderer {
    private static final class CrackPath {
        Vec3d[] dirs;
        float[] widths;
        float delay;
        float span = 0.5f;
    }

    private static final List<CrackPath> PATHS = new ArrayList<>();
    private static long builtSeed = Long.MIN_VALUE;

    private SkyCrackRenderer() {}

    private static void build(long seed) {
        PATHS.clear();
        Random r = new Random(seed);
        double elev = Math.toRadians(55 + r.nextDouble() * 20);
        double az = r.nextDouble() * Math.PI * 2;
        Vec3d c = new Vec3d(Math.cos(elev) * Math.cos(az), Math.sin(elev), Math.cos(elev) * Math.sin(az));
        Vec3d u = c.crossProduct(new Vec3d(0, 1, 0)).normalize();
        Vec3d v = c.crossProduct(u).normalize();
        int main = 6;
        for (int k = 0; k < main; k++) {
            double theta = k * (Math.PI * 2 / main) + r.nextDouble() * 0.5;
            grow(r, c, u, v, 0, 0, theta, 30, 0.020f, 0f, 0);
        }
    }

    private static void grow(Random r, Vec3d c, Vec3d u, Vec3d v, double a, double b, double theta,
                             int steps, float w0, float delay, int depth) {
        CrackPath path = new CrackPath();
        path.delay = delay;
        path.dirs = new Vec3d[steps + 1];
        path.widths = new float[steps + 1];
        double step = 0.05;
        for (int i = 0; i <= steps; i++) {
            path.dirs[i] = c.add(u.multiply(a)).add(v.multiply(b)).normalize();
            path.widths[i] = w0 * (1f - 0.8f * i / steps);
            if (depth < 2 && i > 3 && i < steps - 3 && r.nextDouble() < 0.14) {
                double sign = r.nextBoolean() ? 1 : -1;
                float childDelay = delay + path.span * i / steps;
                grow(r, c, u, v, a, b, theta + sign * (0.5 + r.nextDouble() * 0.6),
                    8 + r.nextInt(8), w0 * 0.55f, childDelay, depth + 1);
            }
            theta += (r.nextDouble() - 0.5) * 0.7;
            a += Math.cos(theta) * step;
            b += Math.sin(theta) * step;
        }
        PATHS.add(path);
    }

    public static void render() {
        float progress = SkyState.crack;
        if (progress <= 0.001f) return;
        MinecraftClient mc = MinecraftClient.getInstance();
        if (mc.world == null || mc.world.getRegistryKey() != World.OVERWORLD) return;
        Camera camera = mc.gameRenderer.getCamera();
        if (camera.getSubmersionType() != CameraSubmersionType.NONE) return;

        if (builtSeed != SkyState.seed) {
            build(SkyState.seed);
            builtSeed = SkyState.seed;
        }

        float time = SkyState.ticks + mc.getTickDelta();
        float pulse = 0.85f + 0.15f * MathHelper.sin(time * 0.2f);
        float fade = Math.min(1f, progress * 4f);
        float radius = mc.gameRenderer.getViewDistance() * 3.2f;

        // только поворот камеры (без сдвига): трещины лежат на сфере вокруг игрока
        Matrix4f mat = new Matrix4f()
            .rotate(RotationAxis.POSITIVE_X.rotationDegrees(camera.getPitch()))
            .rotate(RotationAxis.POSITIVE_Y.rotationDegrees(camera.getYaw() + 180f));

        RenderSystem.disableDepthTest();
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.depthMask(false);
        RenderSystem.setShader(GameRenderer::getPositionColorProgram);

        draw(mat, progress, radius, 3.2f, 1.0f, 0.93f, 0.55f, 0.40f * pulse * fade); // тёплое свечение
        draw(mat, progress, radius, 1.0f, 1.0f, 1.0f, 0.93f, fade);                   // яркая сердцевина

        RenderSystem.depthMask(true);
        RenderSystem.enableCull();
        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }

    private static void draw(Matrix4f mat, float progress, float radius, float widthMul,
                             float r, float g, float b, float a) {
        boolean any = false;
        for (CrackPath p : PATHS) {
            if ((int) (clamp01((progress - p.delay) / p.span) * (p.dirs.length - 1)) > 0) { any = true; break; }
        }
        if (!any) return;

        Tessellator tess = Tessellator.getInstance();
        BufferBuilder bb = tess.getBuffer();
        bb.begin(VertexFormat.DrawMode.QUADS, VertexFormats.POSITION_COLOR);
        for (CrackPath p : PATHS) {
            int vis = (int) (clamp01((progress - p.delay) / p.span) * (p.dirs.length - 1));
            for (int i = 0; i < vis; i++) {
                Vec3d d0 = p.dirs[i];
                Vec3d d1 = p.dirs[i + 1];
                if (d0.y < 0.02 || d1.y < 0.02) continue; // ниже горизонта не рисуем
                Vec3d n = d0.crossProduct(d1.subtract(d0)).normalize();
                double w0 = p.widths[i] * widthMul * radius;
                double w1 = p.widths[i + 1] * widthMul * radius;
                Vec3d q0 = d0.multiply(radius);
                Vec3d q1 = d1.multiply(radius);
                vertex(bb, mat, q0.add(n.multiply(w0)), r, g, b, a);
                vertex(bb, mat, q0.subtract(n.multiply(w0)), r, g, b, a);
                vertex(bb, mat, q1.subtract(n.multiply(w1)), r, g, b, a);
                vertex(bb, mat, q1.add(n.multiply(w1)), r, g, b, a);
            }
        }
        tess.draw();
    }

    private static void vertex(BufferBuilder bb, Matrix4f mat, Vec3d v, float r, float g, float b, float a) {
        bb.vertex(mat, (float) v.x, (float) v.y, (float) v.z).color(r, g, b, a).next();
    }

    private static float clamp01(float x) {
        return x < 0f ? 0f : Math.min(1f, x);
    }
}
