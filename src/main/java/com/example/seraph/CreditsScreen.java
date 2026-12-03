package com.example.seraph;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.sound.PositionedSoundInstance;
import net.minecraft.sound.SoundCategory;
import net.minecraft.sound.SoundEvent;
import net.minecraft.sound.SoundEvents;
import net.minecraft.text.MutableText;
import net.minecraft.text.OrderedText;
import net.minecraft.text.Text;
import net.minecraft.util.Formatting;
import net.minecraft.util.Identifier;

import java.util.ArrayList;
import java.util.List;

/**
 * Титры: текст плавно прокручивается снизу вверх на чёрном фоне (музыка и звуки),
 * останавливается на слове КОНЕЦ, гаснет, затем "Хотя подождите...", чёрный экран
 * с биением сердца и резко - тишина и надпись СТОП. Esc - пропустить.
 */
public class CreditsScreen extends Screen {
    private static final String WAIT_TEXT = "Хотя подождите...";
    private static final String STOP_TEXT = "СТОП";

    private static final int AQUA = 0x55FFFF;
    private static final int WHITE = 0xFFFFFF;
    private static final int GRAY = 0xAAAAAA;

    // музыка (assets/seraphmodel/sounds/credits_music.ogg) - оригинальная, ~128 секунд
    private static final SoundEvent MUSIC = SoundEvent.of(new Identifier("seraphmodel", "credits_music"));

    // тайминги в тиках (20 тиков = 1 секунда)
    private static final int INTRO = 30;        // затемнение экрана
    private static final int SCROLL = 2100;     // прокрутка текста (105 с)
    private static final int END_HOLD = 80;     // КОНЕЦ стоит по центру
    private static final int FADE_TEXT = 40;    // текст гаснет
    private static final int BLACK1 = 30;       // чёрный экран
    private static final int WAIT_IN = 25;
    private static final int WAIT_HOLD = 45;
    private static final int WAIT_OUT = 25;
    private static final int BLACK2 = 50;       // чёрный экран перед СТОП
    private static final int STOP_TIME = 50;    // сколько висит СТОП

    private static final int T_END = INTRO + SCROLL;
    private static final int T_FADE = T_END + END_HOLD;
    private static final int T_BLACK1 = T_FADE + FADE_TEXT;
    private static final int T_WAIT = T_BLACK1 + BLACK1;
    private static final int T_BLACK2 = T_WAIT + WAIT_IN + WAIT_HOLD + WAIT_OUT;
    private static final int STOP_START = T_BLACK2 + BLACK2;
    private static final int TOTAL = STOP_START + STOP_TIME;

    private static final class Item {
        List<OrderedText> lines;
        float scale;
        int rgb;
        float y;      // верх блока в координатах контента
        float h;      // высота блока
        float lineH;
    }

    private final List<Item> items = new ArrayList<>();
    private final List<Item> headers = new ArrayList<>();
    private Item endItem;
    private float cursor;
    private float scrollMax;
    private int nextHeader = 0;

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

    // ---------------- раскладка текста ----------------
    private Item add(String s, float scale, int rgb, boolean bold, float gapAfter) {
        MutableText t = Text.literal(s);
        if (bold) t.formatted(Formatting.BOLD);
        int maxW = Math.max(60, (int) (width * 0.8f / scale));
        Item it = new Item();
        it.lines = textRenderer.wrapLines(t, maxW);
        it.scale = scale;
        it.rgb = rgb;
        it.lineH = 11f * scale;
        it.y = cursor;
        it.h = it.lines.size() * it.lineH;
        items.add(it);
        cursor += it.h + gapAfter;
        return it;
    }

    private void p(String s) { add(s, 1.0f, WHITE, false, 14f); }           // абзац
    private void line(String s) { add(s, 1.0f, WHITE, false, 4f); }          // строка внутри группы
    private void endGroup() { cursor += 10f; }
    private void header(String s) {
        cursor += 26f;
        headers.add(add(s, 1.6f, AQUA, true, 16f));
    }
    private void name(String n, String desc) {
        add(n, 1.4f, WHITE, true, 2f);
        add(desc, 0.9f, GRAY, false, 18f);
    }

    @Override
    protected void init() {
        items.clear();
        headers.clear();
        cursor = 0f;

        p("Любая история рано или поздно подходит к своему завершению.");
        p("И эта — не исключение.");
        p("За время существования этого мира произошло немало событий. Здесь возводились величественные постройки, появлялись целые поселения, заключались союзы и разгорались конфликты. Кто-то обретал богатства, кто-то терял всё нажитое, а кто-то просто находил место, где мог провести время в компании других людей.");
        p("Были грандиозные планы, безумные идеи, неожиданные открытия и моменты, которые вряд ли получится повторить.");
        p("Этот мир видел многое. Он пережил множество приключений, изменений и событий, каждое из которых стало частью общей истории.");
        p("Но за всем этим стояли люди.");
        p("Люди, которые заходили сюда после тяжёлого дня, строили свои первые дома, отправлялись в путешествия, создавали что-то необычное и оставляли после себя след.");
        p("Именно благодаря им этот сезон стал тем, чем он является сейчас.");

        header("СОЗДАТЕЛИ ПРОЕКТА");
        name("Апельсин", "Идейный вдохновитель, организатор и один из создателей сервера.");
        name("Си фай", "Соавтор проекта, организатор и человек, приложивший руку к созданию этого мира.");

        header("ОСОБАЯ БЛАГОДАРНОСТЬ");
        p("Всем игрокам, которые приняли участие в этом сезоне.");
        line("Тем, кто оставался с самого начала.");
        line("Тем, кто присоединился в середине пути.");
        line("Тем, кто провёл здесь сотни часов.");
        line("И даже тем, кто зашёл однажды и больше не вернулся.");
        endGroup();
        p("Каждый из вас внёс свой вклад в эту историю.");
        p("Отдельная благодарность тем, кто помогал с развитием сервера, предлагал идеи, участвовал в мероприятиях, создавал постройки и поддерживал жизнь этого небольшого сообщества.");

        header("ТЕХНИЧЕСКАЯ ЧАСТЬ");
        line("За работу сервера.");
        line("За исправление ошибок.");
        line("За пережитые перезапуски.");
        line("За бесчисленные попытки всё настроить.");
        line("За моменты, когда что-то ломалось совершенно без причины.");
        endGroup();
        p("И, конечно же, за всех криперов, которые решили, что чужие постройки — отличное место для прогулки.");

        header("ПОСЛЕДНИЕ СЛОВА");
        p("Когда-то всё это начиналось с обычного мира Minecraft.");
        p("Несколько игроков, немного ресурсов и огромное количество возможностей.");
        p("Тогда никто не знал, чем всё закончится. Какие постройки появятся, какие истории будут рассказаны и сколько времени мы проведём вместе.");
        p("Теперь же пришло время остановиться.");
        p("Этот сезон завершён.");
        p("Мир останется здесь, сохраняя всё, что было создано за это время. Возможно, кто-то ещё когда-нибудь вернётся сюда, пройдётся по знакомым дорогам и вспомнит, как всё начиналось.");
        p("Спасибо каждому, кто был частью этой истории.");
        p("До встречи в следующем сезоне.");

        cursor += 30f;
        endItem = add("КОНЕЦ", 3.0f, WHITE, true, 14f);
        add("Декабрь 2026 года.", 1.0f, GRAY, false, 0f);

        // прокрутка останавливается, когда КОНЕЦ окажется в центре экрана
        float endCenter = endItem.y + endItem.h / 2f;
        scrollMax = endCenter + height / 2f;
    }

    private float scrollAt(int tick) {
        float p = Math.max(0f, Math.min(1f, (tick - INTRO) / (float) SCROLL));
        float smooth = p * p * (3f - 2f * p);
        return scrollMax * (0.7f * p + 0.3f * smooth); // почти равномерно, с мягкими краями
    }

    // ---------------- звук ----------------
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

        // звон, когда очередной заголовок поднимается в верхнюю часть экрана
        if (ticks >= INTRO && ticks <= T_END) {
            float scroll = scrollAt(ticks);
            while (nextHeader < headers.size()) {
                Item it = headers.get(nextHeader);
                float centerY = height + it.y + it.h / 2f - scroll;
                if (centerY > height * 0.72f) break;
                play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.9f + 0.12f * nextHeader, 1.0f);
                nextHeader++;
            }
        }

        // КОНЕЦ дошёл до центра
        if (ticks == T_END) {
            play(SoundEvents.BLOCK_BEACON_POWER_SELECT, 1.0f, 0.8f);
            play(SoundEvents.BLOCK_AMETHYST_BLOCK_CHIME, 0.7f, 1.0f);
        }

        // "Хотя подождите..." и чёрный экран: тревожное биение сердца
        int bt = ticks - T_WAIT;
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

    // ---------------- отрисовка ----------------
    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float t = ticks + delta;

        // чёрный фон (плавно затемняется в начале)
        float bg = Math.min(1f, t / INTRO);
        ctx.fill(0, 0, width, height, ((int) (bg * 255f) << 24));

        TextRenderer tr = this.textRenderer;

        if (t >= INTRO && t < T_BLACK1) {
            float fadeMul = t > T_FADE ? Math.max(0f, 1f - (t - T_FADE) / FADE_TEXT) : 1f;
            float p = Math.max(0f, Math.min(1f, (t - INTRO) / SCROLL));
            float smooth = p * p * (3f - 2f * p);
            float scroll = scrollMax * (0.7f * p + 0.3f * smooth);
            drawCredits(ctx, tr, scroll, fadeMul);
        } else if (t >= T_WAIT && t < T_BLACK2) {
            float local = t - T_WAIT;
            float alpha;
            if (local < WAIT_IN) alpha = local / WAIT_IN;
            else if (local < WAIT_IN + WAIT_HOLD) alpha = 1f;
            else alpha = 1f - (local - WAIT_IN - WAIT_HOLD) / WAIT_OUT;
            int a = (int) (Math.max(0f, Math.min(1f, alpha)) * 255f);
            if (a > 4) {
                float scale = 2.2f;
                int w = tr.getWidth(WAIT_TEXT);
                ctx.getMatrices().push();
                ctx.getMatrices().translate(width / 2f, height / 2f, 0f);
                ctx.getMatrices().scale(scale, scale, 1f);
                ctx.drawText(tr, WAIT_TEXT, -w / 2, -4, (a << 24) | WHITE, true);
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
        // остальное время - просто чёрный экран
    }

    private void drawCredits(DrawContext ctx, TextRenderer tr, float scroll, float fadeMul) {
        for (Item it : items) {
            float top = height + it.y - scroll;
            if (top > height || top + it.h < 0f) continue;
            float ly = top;
            for (OrderedText line : it.lines) {
                float cy = ly + it.lineH / 2f;
                // плавное появление снизу и исчезновение сверху
                float edge = Math.min(cy, height - cy) / (height * 0.14f);
                float a = Math.max(0f, Math.min(1f, edge)) * fadeMul;
                int ai = (int) (a * 255f);
                if (ai > 4) { // при alpha < 4 Minecraft рисует текст непрозрачным
                    ctx.getMatrices().push();
                    ctx.getMatrices().translate(width / 2f, ly, 0f);
                    ctx.getMatrices().scale(it.scale, it.scale, 1f);
                    ctx.drawText(tr, line, -tr.getWidth(line) / 2, 0, (ai << 24) | it.rgb, true);
                    ctx.getMatrices().pop();
                }
                ly += it.lineH;
            }
        }
    }
}
