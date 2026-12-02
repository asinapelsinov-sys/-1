package com.example.seraph;

import net.minecraft.client.gui.DrawContext;
import net.minecraft.util.math.MathHelper;

/** Белое затемнение экрана (плавно включается/выключается) + короткая белая вспышка. */
public final class WhiteoutState {
    public static boolean on = false;
    public static float pulse = 0f;
    private static float alpha = 0f, prevAlpha = 0f, prevPulse = 0f;

    private WhiteoutState() {}

    public static void set(boolean value) { on = value; }

    public static void tick() {
        prevAlpha = alpha;
        prevPulse = pulse;
        alpha = on ? Math.min(1f, alpha + 1f / 40f) : Math.max(0f, alpha - 1f / 30f); // 2 с вкл, 1.5 с выкл
        pulse = Math.max(0f, pulse - 0.04f);
    }

    public static void reset() {
        on = false;
        alpha = prevAlpha = pulse = prevPulse = 0f;
    }

    public static void render(DrawContext ctx, float tickDelta) {
        float a = MathHelper.lerp(tickDelta, prevAlpha, alpha);
        float p = MathHelper.lerp(tickDelta, prevPulse, pulse);
        float v = Math.max(a * a * (3f - 2f * a), p * 0.9f);
        if (v <= 0.004f) return;
        int ai = Math.min(255, (int) (v * 255f));
        ctx.fill(0, 0, ctx.getScaledWindowWidth(), ctx.getScaledWindowHeight(), (ai << 24) | 0xFFFFFF);
    }
}
