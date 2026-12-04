package com.example.seraph;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.util.Identifier;

/**
 * Звук мини-видео: музыка (один цикл = 25,5 с, перезапускается вместе с видео)
 * и звуки, привязанные ко времени внутри каждой сцены.
 */
public final class VideoAudio {
    public static final int SCENE = 170;       // как в VideoRenderer
    public static final int LOOP = SCENE * 3;  // 510 тиков = 25,5 с

    private static final SoundEvent MUSIC = SoundEvent.of(new Identifier("seraphmodel", "video_music"));
    private static PositionedSoundInstance music;

    private VideoAudio() {}

    public static void startMusic() {
        stopMusic();
        MinecraftClient mc = MinecraftClient.getInstance();
        music = PositionedSoundInstance.master(MUSIC, 1.0f, 0.8f);
        mc.getSoundManager().play(music);
    }

    public static void stopMusic() {
        if (music != null) {
            MinecraftClient.getInstance().getSoundManager().stop(music);
            music = null;
        }
    }

    private static void sfx(SoundEvent event, float pitch, float volume) {
        MinecraftClient.getInstance().getSoundManager().play(PositionedSoundInstance.master(event, pitch, volume));
    }

    /** Вызывается каждый тик, пока видео включено. */
    public static void onTick(int ticks) {
        int lt = ticks % LOOP;
        int scene = lt / SCENE;
        int st = lt % SCENE;

        switch (scene) {
            case 0 -> { // цветок и пчела
                if (st == 4) sfx(SoundEvents.BLOCK_GRASS_PLACE, 1.4f, 0.5f);            // росток
                if (st == 26) sfx(SoundEvents.BLOCK_AZALEA_LEAVES_PLACE, 1.2f, 0.6f);   // листья
                if (st == 50) sfx(SoundEvents.ITEM_BONE_MEAL_USE, 1.0f, 0.5f);          // рост
                if (st == 70) sfx(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.5f, 0.7f);  // цветок раскрылся
                if (st >= 95 && st < 165 && (st - 95) % 14 == 0) {                      // жужжание, пчела ближе - громче
                    float f = Math.min(1f, (st - 95) / 65f);
                    sfx(SoundEvents.ENTITY_BEE_LOOP, 1.0f, 0.25f + 0.45f * f);
                }
                if (st == 160) sfx(SoundEvents.ENTITY_BEE_POLLINATE, 1.0f, 0.6f);       // пчела у цветка
            }
            case 1 -> { // горы
                if (st == 6) sfx(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 0.8f, 0.6f);
                if (st == 40 || st == 105) sfx(SoundEvents.ENTITY_PARROT_AMBIENT, 1.7f, 0.25f); // птицы
                if (st == 75) sfx(SoundEvents.BLOCK_AMETHYST_BLOCK_RESONATE, 1.1f, 0.4f);
            }
            default -> { // пещеры
                if (st == 18 || st == 90 || st == 156) sfx(SoundEvents.BLOCK_POINTED_DRIPSTONE_DRIP_WATER, 1.0f, 0.6f);
                if (st == 52 || st == 128) sfx(SoundEvents.BLOCK_POINTED_DRIPSTONE_DRIP_WATER, 0.8f, 0.5f);
                if (st == 30) sfx(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.8f, 0.45f);  // кристаллы
                if (st == 78) sfx(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.0f, 0.45f);
                if (st == 112) sfx(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 1.2f, 0.45f);
                if (st == 150) sfx(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f, 0.45f);
                if (st == 40 || st == 118) sfx(SoundEvents.ENTITY_BAT_AMBIENT, 1.2f, 0.35f); // летучие мыши
            }
        }
    }
}
