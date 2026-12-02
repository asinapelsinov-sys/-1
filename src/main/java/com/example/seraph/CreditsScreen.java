package com.example.seraph;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.List;

/**
 * Титры: строки плавно появляются и гаснут по очереди на чёрном фоне (с музыкой и звуками),
 * затем пауза с чёрным экраном и биением сердца, и резко - тишина и надпись СТОП.
 * Esc - пропустить.
 */
public class CreditsScreen extends Screen {
    private static final String[] LINES = {
        "Спасибо за игру на Si-mine Aqua Horizon.",
        "Мы побывали в разных местах, нашли новых друзей.",
        "Но это не конец...",
        "Вас ожидает НОВЫЙ сезон.",
        "Увидимся там..."
    };
    private static final String STOP_TEXT = "СТОП";

    // музыка (assets/seraphmodel/sounds/credits_music.ogg) - оригинальная, ~30 секунд
    private static final SoundEvent MUSIC = SoundEvent.of(new Identifier("seraphmodel", "credits_music"));
    // звук появления каждой строки: высота тона
    private static final float[] CHIME_PITCH = {1.0f, 1.12f, 1.26f, 1.5f, 1.0f};

    // тайминги в тиках (20 тиков = 1 секунда)
    private static final int INTRO = 30;      // затемнение экрана
    private static final int FADE_IN = 20;
    private static final int HOLD = 55;
    private static final int FADE_OUT = 20;
    private static final int LINE_TIME = FADE_IN + HOLD + FADE_OUT;
    private static final int BLACK = 50;      // пустой чёрный экран перед СТОП
    private static final int STOP_TIME = 50;  // сколько висит СТОП

    private static final int STOP_START = INTRO + LINES.length * LINE_TIME + BLACK;
    private static final int TOTAL = STOP_START + STOP_TIME;

    private int ticks = 0;
    private boolean silenced = false;
    private PositionedSoundInstance music;

    public CreditsScreen() {
        super(Text.literal("Credits"));
    }

    @Override
    public boolean shouldPause() {
        return false; // мир (и сервер) не ставится на паузу
    }

    private void play(SoundEvent event, float pitch, float volume) {
        if (client != null) {
            client.getSoundManager().play(PositionedSoundInstance.master(event, pitch, volume));
        }
    }

    private void startAudio() {
        if (client == null) return;
        client.getSoundManager().stopSounds(null, SoundCategory.MUSIC); // выключаем обычную музыку игры
        music = PositionedSoundInstance.master(MUSIC, 1.0f, 1.0f);
        client.getSoundManager().play(music);
        play(SoundEvents.AMBIENT_UNDERWATER_ENTER, 1.0f, 0.6f);
    }

    @Override
    public void tick() {
        ticks++;

        if (ticks == 1) startAudio();

        // звон при появлении каждой строки
        int lt = ticks - INTRO;
        if (lt >= 0 && lt < LINES.length * LINE_TIME && lt % LINE_TIME == 0) {
            int idx = lt / LINE_TIME;
            play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, CHIME_PITCH[idx], 1.0f);
            if (idx == 3) { // "НОВЫЙ сезон"
                play(SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.2f, 0.7f);
            }
        }

        // чёрный экран: тревожное биение сердца
        int bt = ticks - (STOP_START - BLACK);
        if (bt >= 10 && ticks < STOP_START && (bt - 10) % 22 == 0) {
            play(SoundEvents.ENTITY_WARDEN_HEARTBEAT, 1.0f, 1.0f);
        }

        // СТОП: мгновенная тишина и резкий удар
        if (!silenced && ticks >= STOP_START && client != null) {
            silenced = true;
            client.getSoundManager().stopAll();
            play(SoundEvents.BLOCK_ANVIL_LAND, 0.6f, 1.5f);
        }

        if (ticks >= TOTAL) {
            close();
        }
    }

    @Override
    public void removed() {
        // если титры пропустили через Esc - музыка не должна играть дальше
        if (client != null && music != null) {
            client.getSoundManager().stop(music);
        }
        super.removed();
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float t = ticks + delta;

        // чёрный фон (плавно затемняется в начале)
        float bg = Math.min(1f, t / INTRO);
        ctx.fill(0, 0, width, height, ((int) (bg * 255f) << 24));

        TextRenderer tr = this.textRenderer;
        float lt = t - INTRO;

        if (lt >= 0 && t < STOP_START - BLACK) {
            int idx = Math.min(LINES.length - 1, (int) (lt / LINE_TIME));
            float local = lt - idx * LINE_TIME;

            float alpha;
            if (local < FADE_IN) alpha = local / FADE_IN;
            else if (local < FADE_IN + HOLD) alpha = 1f;
            else alpha = 1f - (local - FADE_IN - HOLD) / FADE_OUT;
            alpha = Math.max(0f, Math.min(1f, alpha));

            int a = (int) (alpha * 255f);
            if (a > 4) { // при alpha < 4 Minecraft рисует текст непрозрачным
                int rgb = idx == 3 ? 0x55FFFF : 0xFFFFFF; // "НОВЫЙ сезон" - цвета аква
                int color = (a << 24) | rgb;

                float scale = 1.8f;
                List<OrderedText> wrapped = tr.wrapLines(Text.literal(LINES[idx]), (int) (width * 0.85f / scale));
                ctx.getMatrices().push();
                ctx.getMatrices().translate(width / 2f, height / 2f, 0f);
                ctx.getMatrices().scale(scale, scale, 1f);
                int totalH = wrapped.size() * 10;
                int y = -totalH / 2;
                for (OrderedText line : wrapped) {
                    ctx.drawText(tr, line, -tr.getWidth(line) / 2, y, color, true);
                    y += 10;
                }
                ctx.getMatrices().pop();
            }
        } else if (t >= STOP_START) {
            Text stop = Text.literal(STOP_TEXT).formatted(Formatting.BOLD);
            int w = tr.getWidth(stop);
            float scale = Math.min(12f, width * 0.8f / w);
            ctx.getMatrices().push();
            ctx.getMatrices().translate(width / 2f, height / 2f, 0f);
            ctx.getMatrices().scale(scale, scale, 1f);
            ctx.drawText(tr, stop, -w / 2, -4, 0xFFE02020, false);
            ctx.getMatrices().pop();
        }
        // между последней строкой и СТОП - просто чёрный экран
    }
}
