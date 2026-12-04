package com.example.seraph;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/**
 * Мини-видео в углу экрана: три сцены по кругу.
 *  1) цветок вырастает из земли, к нему подлетает пчела;
 *  2) красивые горы на закате;
 *  3) тёмные пещеры со светящимися кристаллами.
 * Всё рисуется кодом (пиксель-арт 128x72), никаких файлов не нужно.
 */
public final class VideoRenderer {
    private static final int W = 128, H = 72;
    private static final int SCENE = 170;   // длительность сцены в тиках (8,5 с)
    private static final int FADE = 12;     // затемнение между сценами

    private VideoRenderer() {}

    // ---------------- вспомогательные функции ----------------
    private static int c(int r, int g, int b) { return 0xFF000000 | (r << 16) | (g << 8) | b; }
    private static int ca(int a, int r, int g, int b) { return (a << 24) | (r << 16) | (g << 8) | b; }

    private static void rect(DrawContext g, int x, int y, int w, int h, int col) {
        if (w > 0 && h > 0) g.fill(x, y, x + w, y + h, col);
    }

    private static int mixc(int c1, int c2, float t) {
        int r = (int) MathHelper.lerp(t, (c1 >> 16) & 255, (c2 >> 16) & 255);
        int gg = (int) MathHelper.lerp(t, (c1 >> 8) & 255, (c2 >> 8) & 255);
        int b = (int) MathHelper.lerp(t, c1 & 255, c2 & 255);
        return c(r, gg, b);
    }

    private static void gradient(DrawContext g, int y0, int y1, int top, int bottom, int bands) {
        for (int i = 0; i < bands; i++) {
            int ya = y0 + (y1 - y0) * i / bands;
            int yb = y0 + (y1 - y0) * (i + 1) / bands;
            if (yb > ya) rect(g, 0, ya, W, yb - ya, mixc(top, bottom, (i + 0.5f) / bands));
        }
    }

    private static void disc(DrawContext g, int cx, int cy, int rad, int col) {
        for (int dy = -rad; dy <= rad; dy++) {
            int half = (int) Math.sqrt(rad * rad - dy * dy + 0.0);
            rect(g, cx - half, cy + dy, 2 * half + 1, 1, col);
        }
    }

    private static float clamp01(float x) { return x < 0f ? 0f : Math.min(1f, x); }
    private static float easeOut(float x) { return 1f - (1f - x) * (1f - x); }
    private static float easeInOut(float x) { return x * x * (3f - 2f * x); }

    private static int hash(int n) {
        n = (n << 13) ^ n;
        return (n * (n * n * 15731 + 789221) + 1376312589) & 0x7fffffff;
    }

    // ---------------- главный вызов ----------------
    /** true - видео растянуто на весь экран; false - маленькое окно в правом верхнем углу. */
    private static final boolean FULLSCREEN = true;

    public static void render(DrawContext ctx, float tickDelta) {
        float shown = MathHelper.lerp(tickDelta, VideoState.prevShown, VideoState.shown);
        if (shown <= 0.01f) return;

        float t = VideoState.ticks + tickDelta;
        int gw = ctx.getScaledWindowWidth();
        int gh = ctx.getScaledWindowHeight();

        int x0, y0, ww, wh;
        float sx, sy;
        if (FULLSCREEN) {
            x0 = 0;
            y0 = 0;
            ww = gw;
            wh = gh;
            sx = gw / (float) W;   // растягиваем 128x72 на весь экран
            sy = gh / (float) H;
        } else {
            int s = Math.max(1, Math.round(gw * 0.27f / W));
            ww = W * s;
            wh = H * s;
            x0 = gw - ww - 10 + (int) ((1f - easeOut(shown)) * (ww + 20));
            y0 = 10;
            sx = s;
            sy = s;
            // рамка окна
            ctx.fill(x0 - 3, y0 - 3, x0 + ww + 3, y0 + wh + 3, 0xFF0B0B0B);
            ctx.fill(x0 - 2, y0 - 2, x0 + ww + 2, y0 + wh + 2, 0xFFB8B8B8);
            ctx.fill(x0 - 1, y0 - 1, x0 + ww + 1, y0 + wh + 1, 0xFF000000);
        }

        ctx.enableScissor(x0, y0, x0 + ww, y0 + wh);
        ctx.getMatrices().push();
        ctx.getMatrices().translate(x0, y0, 0f);
        ctx.getMatrices().scale(sx, sy, 1f);

        int total = SCENE * 3;
        float lt = t % total;
        int scene = (int) (lt / SCENE);
        float st = lt - scene * SCENE;

        switch (scene) {
            case 0 -> scene1(ctx, st);
            case 1 -> scene2(ctx, st);
            default -> scene3(ctx, st);
        }

        // плавный переход через чёрное между сценами
        float fa = 0f;
        if (st < FADE) fa = 1f - st / FADE;
        else if (st > SCENE - FADE) fa = (st - (SCENE - FADE)) / FADE;
        if (fa > 0.01f) rect(ctx, 0, 0, W, H, ca((int) (fa * 255f), 0, 0, 0));

        ctx.getMatrices().pop();
        ctx.disableScissor();

        // на весь экран: плавное появление и исчезновение через чёрное
        if (FULLSCREEN && shown < 1f) {
            int a = (int) ((1f - easeOut(shown)) * 255f);
            if (a > 0) ctx.fill(0, 0, gw, gh, ca(a, 0, 0, 0));
        }
    }

    // ---------------- сцена 1: цветок и пчела ----------------
    private static void cloud(DrawContext g, int x, int y) {
        int w = ca(235, 255, 255, 255);
        rect(g, x, y + 2, 18, 4, w);
        rect(g, x + 3, y, 10, 3, w);
        rect(g, x + 10, y + 1, 8, 3, w);
    }

    private static void bee(DrawContext g, int x, int y, boolean flap) {
        rect(g, x, y + 1, 6, 3, c(250, 205, 40));          // тело
        rect(g, x + 2, y + 1, 1, 3, c(30, 24, 20));        // полоски
        rect(g, x + 4, y + 1, 1, 3, c(30, 24, 20));
        rect(g, x + 5, y + 2, 1, 1, c(15, 15, 15));        // глаз
        rect(g, x - 1, y + 2, 1, 1, c(30, 24, 20));        // жало
        rect(g, x + 1, y - (flap ? 2 : 1), 3, flap ? 2 : 1, ca(220, 255, 255, 255)); // крылья
    }

    private static void scene1(DrawContext g, float t) {
        gradient(g, 0, 56, c(110, 185, 255), c(205, 235, 255), 16);
        disc(g, 104, 14, 11, ca(40, 255, 245, 170));
        disc(g, 104, 14, 8, c(255, 244, 170));
        cloud(g, Math.floorMod((int) (t * 0.18f) + 10, 170) - 25, 10);
        cloud(g, Math.floorMod((int) (t * 0.12f) + 90, 170) - 25, 20);

        // дальние холмы
        for (int x = 0; x < W; x++) {
            int hy = 49 + (int) Math.round(3 * Math.sin(x * 0.08) + 2 * Math.sin(x * 0.21 + 1));
            rect(g, x, hy, 1, 56 - hy, c(120, 190, 105));
        }

        // земля
        rect(g, 0, 56, W, H - 56, c(104, 72, 46));
        rect(g, 0, 56, W, 3, c(88, 172, 64));
        rect(g, 0, 56, W, 1, c(120, 205, 84));
        for (int i = 0; i < 40; i++) {
            rect(g, (i * 53) % W, 60 + (i * 29) % 11, 2, 1, c(86, 58, 36));
        }
        for (int i = 0; i < 26; i++) {
            int h = 2 + i % 3;
            int sway = (int) Math.round(Math.sin(t * 0.1 + i));
            rect(g, (i * 41 + 7) % W + sway, 56 - h, 1, h, c(70, 150, 52));
        }

        // цветок: растёт из земли
        int fx = 64;
        float gp = clamp01(t / 70f);
        int stemH = (int) (24 * easeOut(gp));
        float sway = gp >= 1f ? (float) Math.sin(t * 0.08) * 1.5f : 0f;
        if (gp < 0.1f) rect(g, fx - 2, 55, 5, 1, c(88, 60, 38)); // холмик земли
        for (int i = 0; i < stemH; i++) {
            float k = i / 24f;
            int dx = Math.round(sway * k * k);
            rect(g, fx - 1 + dx, 55 - i, 2, 1, c(52, 140, 60));
        }
        int hx = fx + Math.round(sway);
        int hy = 55 - stemH;

        if (gp > 0.35f) { // листья
            float lg = clamp01((gp - 0.35f) / 0.4f);
            int len = (int) (6 * lg);
            int ly = 55 - (int) (stemH * 0.35f);
            for (int i = 0; i < len; i++) rect(g, fx - 2 - i, ly - i / 2, 1, 2, c(70, 170, 80));
            int ry = 55 - (int) (stemH * 0.6f);
            for (int i = 0; i < len; i++) rect(g, fx + 1 + i, ry - i / 2, 1, 2, c(70, 170, 80));
        }

        if (gp >= 0.9f) { // бутон и цветение
            float bp = clamp01((t - 70f) / 45f);
            if (bp <= 0f) {
                rect(g, hx - 1, hy - 2, 3, 3, c(80, 170, 70));
            } else {
                int rad = 1 + (int) (5 * easeOut(bp));
                for (int k = 0; k < 8; k++) {
                    double ang = k * Math.PI / 4;
                    int px = hx + (int) Math.round(Math.cos(ang) * rad);
                    int py = hy + (int) Math.round(Math.sin(ang) * rad);
                    rect(g, px - 1, py - 1, 3, 3, k % 2 == 0 ? c(255, 110, 165) : c(255, 160, 200));
                }
                rect(g, hx - 1, hy - 1, 3, 3, c(255, 215, 60));
            }

            // пчела подлетает и кружит над цветком
            float bt = t - 95f;
            if (bt > 0f) {
                int tx = hx + 9, ty = hy - 7;
                float f = clamp01(bt / 65f);
                float bx, by;
                if (f < 1f) {
                    float e = easeInOut(f);
                    bx = MathHelper.lerp(e, -10f, tx);
                    by = MathHelper.lerp(e, 6f, ty) + (float) Math.sin(f * 14f) * 4f * (1f - f);
                } else {
                    float h = bt - 65f;
                    bx = tx + (float) Math.cos(h * 0.12f) * 8f;
                    by = ty + (float) Math.sin(h * 0.24f) * 3f;
                }
                bee(g, Math.round(bx), Math.round(by), ((int) (t * 1.5f)) % 2 == 0);
            }
        }
    }

    // ---------------- сцена 2: горы ----------------
    private static void mountains(DrawContext g, float t, float speed, float ph, int base, int amp,
                                  int col, boolean snow) {
        for (int x = 0; x < W; x++) {
            float wx = x + t * speed;
            float v = (1f - Math.abs((float) Math.sin(wx * 0.07f + ph))) * 0.6f
                    + (1f - Math.abs((float) Math.sin(wx * 0.16f + ph * 1.7f))) * 0.3f
                    + (1f - Math.abs((float) Math.sin(wx * 0.37f + ph * 2.3f))) * 0.1f;
            int y = base - (int) (v * amp);
            rect(g, x, y, 1, H - y, col);
            if (snow && v > 0.72f) {
                rect(g, x, y, 1, Math.min(4, (int) ((v - 0.72f) * 14f) + 1), c(250, 240, 245));
            }
        }
    }

    private static void mist(DrawContext g, int y, int h) {
        for (int i = 0; i < h; i++) {
            float k = 1f - Math.abs(i - h / 2f) / (h / 2f);
            rect(g, 0, y + i, W, 1, ca((int) (46 * k), 255, 205, 195));
        }
    }

    private static void scene2(DrawContext g, float t) {
        gradient(g, 0, 26, c(36, 44, 105), c(150, 90, 150), 10);
        gradient(g, 26, 50, c(150, 90, 150), c(255, 196, 125), 12);

        for (int i = 0; i < 18; i++) { // звёзды мерцают
            if (((int) (t * 0.1f) + i) % 3 != 0) rect(g, (i * 47 + 5) % W, (i * 13) % 24, 1, 1, ca(200, 255, 255, 255));
        }

        disc(g, 64, 44, 13, ca(40, 255, 210, 150)); // закатное солнце
        disc(g, 64, 44, 9, ca(80, 255, 220, 160));
        disc(g, 64, 44, 6, c(255, 238, 185));

        mountains(g, t, 0.05f, 0.0f, 44, 22, c(128, 102, 152), true);
        mist(g, 44, 12);
        mountains(g, t, 0.12f, 3.1f, 54, 18, c(84, 72, 120), true);
        mist(g, 54, 10);
        mountains(g, t, 0.25f, 5.7f, 64, 14, c(36, 38, 68), false);

        for (int i = 0; i < 3; i++) { // птицы
            int bx = (int) ((t * 0.5f + i * 55) % 160) - 16;
            int by = (int) (12 + i * 6 + Math.sin(t * 0.12 + i) * 2);
            boolean up = ((int) (t * 0.3f) + i) % 2 == 0;
            int dark = c(40, 30, 60);
            rect(g, bx, by + (up ? 0 : 1), 1, 1, dark);
            rect(g, bx + 1, by + 1, 1, 1, dark);
            rect(g, bx + 2, by + (up ? 0 : 1), 1, 1, dark);
        }
    }

    // ---------------- сцена 3: тёмные пещеры ----------------
    private static int ceilY(int x, float sc) {
        float wx = x + sc;
        int idx = (int) Math.floor(wx / 9f);
        float u = wx / 9f - idx;
        int base = 9 + (int) Math.round(5 * Math.sin(wx * 0.05) + 3 * Math.sin(wx * 0.13 + 1));
        float spike = Math.max(0f, 1f - Math.abs(u - 0.5f) * 3.2f) * (3 + hash(idx) % 9);
        return base + (int) spike;
    }

    private static int floorY(int x, float sc) {
        float wx = x + sc + 40f;
        int idx = (int) Math.floor(wx / 11f);
        float u = wx / 11f - idx;
        int base = 60 - (int) Math.round(4 * Math.sin(wx * 0.045 + 2) + 2 * Math.sin(wx * 0.15));
        float spike = Math.max(0f, 1f - Math.abs(u - 0.5f) * 3.2f) * (3 + hash(idx + 77) % 8);
        return base - (int) spike;
    }

    private static void scene3(DrawContext g, float t) {
        float sc = t * 0.35f;
        rect(g, 0, 0, W, H, c(12, 12, 20));
        for (int x = 0; x < W; x += 7) rect(g, x, 0, 1, H, c(15, 15, 24));

        int rock = c(28, 26, 36), edge = c(52, 50, 66);
        for (int x = 0; x < W; x++) {
            int cy = ceilY(x, sc);
            rect(g, x, 0, 1, cy, rock);
            rect(g, x, cy - 1, 1, 1, edge);
            int fy = floorY(x, sc);
            rect(g, x, fy, 1, H - fy, rock);
            rect(g, x, fy, 1, 1, edge);
        }

        // светящиеся кристаллы на полу
        for (int i = 0; i < 6; i++) {
            int sx = Math.floorMod((int) (i * 53 + 20 - sc - 40 + 20), 6 * 53) - 20;
            if (sx < -4 || sx > W + 4) continue;
            int fy = floorY(Math.max(0, Math.min(W - 1, sx)), sc);
            float pulse = 0.5f + 0.5f * (float) Math.sin(t * 0.1 + i);
            boolean aqua = i % 2 == 0;
            int gr = aqua ? 90 : 190, gg = aqua ? 230 : 110, gb = 255;
            for (int rr : new int[]{16, 12, 8, 5}) {
                rect(g, sx - rr, fy - 4 - rr, 2 * rr, 2 * rr, ca((int) (10 + 10 * pulse), gr, gg, gb));
            }
            int main = aqua ? c(120, 240, 255) : c(200, 130, 255);
            int dark = aqua ? c(70, 190, 230) : c(140, 80, 210);
            rect(g, sx - 1, fy - 6, 3, 6, main);
            rect(g, sx, fy - 8, 1, 2, c(235, 250, 255));
            rect(g, sx - 2, fy - 3, 1, 3, dark);
        }

        // летучие мыши
        for (int i = 0; i < 2; i++) {
            int bx = (int) ((t * 0.8f + i * 70) % 170) - 20;
            int by = (int) (22 + i * 9 + Math.sin(t * 0.2 + i) * 3);
            boolean up = ((int) (t * 0.35f) + i) % 2 == 0;
            int d = c(6, 6, 10);
            rect(g, bx, by, 2, 2, d);
            rect(g, bx - 3, by + (up ? -1 : 1), 3, 1, d);
            rect(g, bx + 2, by + (up ? -1 : 1), 3, 1, d);
        }

        // виньетка
        for (int i = 0; i < 16; i++) {
            int a = (16 - i) * 7;
            rect(g, i, 0, 1, H, ca(a, 0, 0, 0));
            rect(g, W - 1 - i, 0, 1, H, ca(a, 0, 0, 0));
        }
    }
}
