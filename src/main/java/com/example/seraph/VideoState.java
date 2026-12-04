package com.example.seraph;

/** Состояние окна мини-видео (включено/выключено, время анимации, плавное появление, звук). */
public final class VideoState {
    public static boolean on = false;
    public static int ticks = 0;
    public static float shown = 0f, prevShown = 0f;

    private VideoState() {}

    public static void set(boolean value) {
        if (value && !on) {
            ticks = 0;
            on = true;
            VideoAudio.startMusic();
        } else if (!value && on) {
            on = false;
            VideoAudio.stopMusic();
        }
    }

    public static void tick() {
        prevShown = shown;
        if (on) {
            ticks++;
            shown = Math.min(1f, shown + 0.1f);
            if (ticks % VideoAudio.LOOP == 0) VideoAudio.startMusic(); // новый круг - музыка с начала
            VideoAudio.onTick(ticks);
        } else {
            shown = Math.max(0f, shown - 0.1f);
        }
    }

    public static void reset() {
        on = false;
        ticks = 0;
        shown = prevShown = 0f;
        VideoAudio.stopMusic();
    }
}
