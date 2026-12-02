package com.example.seraph;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.math.MathHelper;
import net.minecraft.util.math.Vec3d;

/** Клиентское состояние "расколотого неба": трещины, затем небо становится бледно-жёлтым. */
public final class SkyState {
    // бледно-жёлтый (небо / облака)
    public static final double SKY_R = 0.99, SKY_G = 0.95, SKY_B = 0.66;
    public static final double CLOUD_R = 1.0, CLOUD_G = 0.97, CLOUD_B = 0.80;

    private static final int CRACK_DONE = 90;   // тик, когда трещины выросли полностью (вспышка + звон стекла)
    private static final int FADE_START = 85;   // с этого тика небо начинает желтеть
    private static final int FADE_TIME = 100;   // длительность перекраски

    public static boolean active = false;
    public static int ticks = 0;
    public static int seed = 0;
    public static float crack = 0f;  // рост трещин 0..1.2
    public static float tint = 0f;   // степень перекраски 0..1

    private SkyState() {}

    public static void set(boolean on, int newSeed, boolean instant) {
        if (on) {
            seed = newSeed;
            active = true;
            if (instant) {
                ticks = FADE_START + FADE_TIME;
                crack = 1.2f;
                tint = 1f;
            } else {
                ticks = 0;
                crack = 0f;
                play(SoundEvents.ENTITY_LIGHTNING_BOLT_THUNDER, 0.6f, 2.0f);
            }
        } else {
            active = false;
        }
    }

    public static void tick() {
        if (active) {
            ticks++;
            crack = Math.min(1.2f, ticks / 75f);
            if (ticks == CRACK_DONE) {
                WhiteoutState.pulse = 1f; // вспышка
                play(SoundEvents.BLOCK_GLASS_BREAK, 0.5f, 2.0f);
            }
            float s = MathHelper.clamp((ticks - FADE_START) / (float) FADE_TIME, 0f, 1f);
            tint = s * s * (3f - 2f * s);
        } else {
            ticks = 0;
            crack = Math.max(0f, crack - 0.05f);
            tint = Math.max(0f, tint - 0.02f);
        }
    }

    public static void reset() {
        active = false;
        ticks = 0;
        crack = 0f;
        tint = 0f;
    }

    public static Vec3d blend(Vec3d base, float t, double r, double g, double b) {
        double k = t;
        return new Vec3d(MathHelper.lerp(k, base.x, r), MathHelper.lerp(k, base.y, g), MathHelper.lerp(k, base.z, b));
    }

    private static void play(SoundEvent event, float pitch, float volume) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(event, pitch, volume));
    }
}
