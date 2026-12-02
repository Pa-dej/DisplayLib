package padej.displayLib.script.api;

import padej.displayLib.ui.WidgetRotation;
import padej.displayLib.ui.widgets.ItemDisplayButtonWidget;
import padej.displayLib.ui.widgets.TextDisplayButtonWidget;
import padej.displayLib.ui.widgets.Widget;

/**
 * Виджет экрана, с точки зрения скрипта.
 *
 * <p>Приходит первым аргументом обработчика клика
 * ({@code void onBuy(dyn widget, dyn player)}) и возвращается из
 * {@code screen.widget("id")}. Объект один на виджет на всё время жизни экрана:
 * {@code screen.widget("a") == screen.widget("a")}.</p>
 *
 * <pre>
 * dyn label = screen.widget("counter");
 * label.text("Счётчик: " + n);
 * label.bgColor(40, 80, 40);
 * label.bgAlpha(200);
 * label.visible(n &gt; 0);
 * widget.tooltip("Нажато " + n + " раз");
 * </pre>
 */
public final class WidgetAPI {
    private final String id;
    private final Widget widget;
    private final Runnable framesChanged;

    public WidgetAPI(String id, Widget widget) {
        this(id, widget, null);
    }

    public WidgetAPI(String id, Widget widget, Runnable framesChanged) {
        this.id = id;
        this.widget = widget;
        this.framesChanged = framesChanged;
    }

    /** Идентификатор виджета из файла экрана (может быть {@code null}). */
    public String id() {
        return id;
    }

    /** {@code "TEXT_BUTTON"}, {@code "SPRITE_BUTTON"} или {@code "ITEM_BUTTON"}. */
    public String type() {
        return widget instanceof TextDisplayButtonWidget t ? (t.isSprite() ? "SPRITE_BUTTON" : "TEXT_BUTTON")
                : widget instanceof ItemDisplayButtonWidget ? "ITEM_BUTTON"
                : widget.getClass().getSimpleName();
    }

    /** Жива ли сущность виджета. */
    public boolean valid() {
        return widget.isValid();
    }

    // ---- текст (только TEXT_BUTTON) ----

    /** Текущий текст; {@code null} у предметных виджетов. */
    public String text() {
        return widget instanceof TextDisplayButtonWidget t && t.isValid() ? t.getText() : null;
    }

    /**
     * Установить текст. Строка - как есть; таблица/массив сегментов - как в файле экрана
     * ({@code [{text: "x3", color: "gray"}, {sprite: "item/iron_ingot"}]}). У предметных виджетов ничего не делает.
     */
    public void text(Object text) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setText(toComponent(text));
        }
    }

    /**
     * Кадровая анимация текста: {@code frames(["Загрузка", "Загрузка.", "Загрузка.."], 5)} - кадры
     * (строки или сегменты, как в {@link #text(Object)}) сменяются каждые {@code interval} тиков.
     * Пустой список или null - убрать анимацию. Обычный {@code text(...)} тоже её отменяет.
     */
    public void frames(Object list, int interval) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setFrames(frameComponents(list), interval);
            if (framesChanged != null) framesChanged.run();
        }
    }

    /** Кадры при наведении (см. {@link #frames(Object, int)}); на публичных экранах не показываются. */
    public void hoveredFrames(Object list, int interval) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setHoveredFrames(frameComponents(list), interval);
            if (framesChanged != null) framesChanged.run();
        }
    }

    private static net.kyori.adventure.text.Component[] frameComponents(Object list) {
        if (list == null) return null;
        java.util.List<?> items = list instanceof java.util.List<?> l ? l
                : list instanceof Object[] a ? java.util.Arrays.asList(a) : null;
        if (items == null || items.isEmpty()) return null;
        net.kyori.adventure.text.Component[] out = new net.kyori.adventure.text.Component[items.size()];
        for (int i = 0; i < out.length; i++) out[i] = toComponent(items.get(i));
        return out;
    }

    /** Установить текст, показываемый при наведении (форматы как у {@link #text(Object)}). */
    public void hoveredText(Object text) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setHoveredText(toComponent(text));
        }
    }

    /** Показать спрайт атласа вместо текста: {@code sprite("item/diamond_sword")} (атлас по префиксу). */
    public void sprite(String sprite) {
        sprite(null, sprite);
    }

    /** Показать спрайт из указанного атласа: {@code sprite("minecraft:blocks", "block/bricks")}. */
    public void sprite(String atlas, String sprite) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setText(padej.displayLib.ui.ScreenSupport.spriteComponent(atlas, sprite));
        }
    }

    /** Спрайт с тинтом: {@code sprite("minecraft:gui", "hud/heart/full", "#ff5555")}; цвет - имя или hex. */
    public void sprite(String atlas, String sprite, String color) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setText(padej.displayLib.ui.ScreenSupport.spriteComponent(atlas, sprite, padej.displayLib.ui.ScreenSupport.parseColorPublic(color)));
        }
    }

    /** Перекрасить текущий спрайт/текст (тинт): {@code spriteColor("gold")}; null - без тинта. */
    public void spriteColor(String color) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            net.kyori.adventure.text.format.TextColor c = padej.displayLib.ui.ScreenSupport.parseColorPublic(color);
            t.setText(t.targetText().color(c != null ? c : net.kyori.adventure.text.format.NamedTextColor.WHITE));
        }
    }

    /** Голова игрока вместо текста/спрайта: {@code player("Steve")}, {@code player("Steve", false)} - без шапки. Текстуру клиент берёт по нику. */
    public void player(String name) { player(name, true); }
    public void player(String name, boolean hat) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setText(padej.displayLib.ui.ScreenSupport.headComponent(name, hat, null));
        }
    }

    /** Спрайт при наведении (SPRITE_BUTTON). */
    public void hoveredSprite(String atlas, String sprite) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setHoveredText(padej.displayLib.ui.ScreenSupport.spriteComponent(atlas, sprite));
        }
    }

    private static net.kyori.adventure.text.Component toComponent(Object text) {
        Object v = padej.displayLib.config.JmcValues.toJava(text); // JTable/JArray -> Map/List
        if (v instanceof java.util.Map<?, ?> m) v = java.util.List.of(m);
        if (v instanceof java.util.List<?>) return padej.displayLib.ui.ScreenSupport.parseFormattedText(v);
        return net.kyori.adventure.text.Component.text(String.valueOf(v));
    }

    /** Цвет фона 0–255 (только TEXT_BUTTON). */
    public void bgColor(double r, double g, double b) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setBackgroundColor(clamp(r), clamp(g), clamp(b));
        }
    }

    /** Прозрачность фона 0–255 (только TEXT_BUTTON). */
    public void bgAlpha(double alpha) {
        if (widget instanceof TextDisplayButtonWidget t && t.isValid()) {
            t.setBackgroundAlpha(clamp(alpha));
        }
    }

    // ---- общие ----

    /** Масштаб [x, y, z]. */
    public java.util.List<Double> scale() {
        float[] s = widget instanceof TextDisplayButtonWidget t ? t.getScale() : widget instanceof ItemDisplayButtonWidget i ? i.getScale() : new float[3];
        return java.util.List.of((double) s[0], (double) s[1], (double) s[2]);
    }

    /** Сменить масштаб: {@code scale(0.5)} (равномерно), {@code scale(0.5, 0.5, 1)}, с последним аргументом ticks - плавно. */
    public void scale(double s) { scale(s, s, s, 1); }
    public void scale(double s, int ticks) { scale(s, s, s, ticks); }
    public void scale(double x, double y, double z) { scale(x, y, z, 1); }
    public void scale(double x, double y, double z, int ticks) {
        if (widget instanceof TextDisplayButtonWidget t) t.setScale((float) x, (float) y, (float) z, ticks);
        else if (widget instanceof ItemDisplayButtonWidget i) i.setScale((float) x, (float) y, (float) z, ticks);
    }

    /** translation [x, y, z] - смещение сущности относительно позиции (x вправо, y вверх для зрителя). */
    public java.util.List<Double> translation() {
        float[] s = widget instanceof TextDisplayButtonWidget t ? t.getTranslation() : widget instanceof ItemDisplayButtonWidget i ? i.getTranslation() : new float[3];
        return java.util.List.of((double) s[0], (double) s[1], (double) s[2]);
    }

    /** Сместить виджет: {@code translation(0, 0.1, 0)} сразу, {@code translation(0, 0.1, 0, 10)} - плавно за 10 тиков. Зона наведения едет вместе. */
    public void translation(double x, double y, double z) { translation(x, y, z, 1); }
    public void translation(double x, double y, double z, int ticks) {
        if (widget instanceof TextDisplayButtonWidget t) t.setTranslation((float) x, (float) y, (float) z, ticks);
        else if (widget instanceof ItemDisplayButtonWidget i) i.setTranslation((float) x, (float) y, (float) z, ticks);
    }

    /** Поворот в плоскости экрана, градусы (+ = против часовой). */
    public double rotation() {
        return widget instanceof TextDisplayButtonWidget t ? t.getRotation()
                : widget instanceof ItemDisplayButtonWidget i ? i.getRotation() : 0;
    }

    /** Повернуть: {@code rotation(45)} - сразу, {@code rotation(45, 10)} - плавно за 10 тиков (клиент интерполирует). */
    public void rotation(double degrees) { rotation(degrees, 1); }

    public void rotation(double degrees, int ticks) {
        if (widget instanceof TextDisplayButtonWidget t) t.setRotation((float) degrees, ticks);
        else if (widget instanceof ItemDisplayButtonWidget i) i.setRotation((float) degrees, ticks);
    }

    /** Углы [X, Y, Z] в градусах. */
    public java.util.List<Double> rotationXYZ() {
        WidgetRotation angles = widget instanceof TextDisplayButtonWidget t ? t.getRotationXYZ()
                : widget instanceof ItemDisplayButtonWidget i ? i.getRotationXYZ() : WidgetRotation.ZERO;
        return java.util.List.of((double) angles.x(), (double) angles.y(), (double) angles.z());
    }

    public void rotation(double x, double y, double z) { rotation(x, y, z, 1); }

    public void rotation(double x, double y, double z, int ticks) {
        if (widget instanceof TextDisplayButtonWidget t) t.setRotation((float) x, (float) y, (float) z, ticks);
        else if (widget instanceof ItemDisplayButtonWidget i) i.setRotation((float) x, (float) y, (float) z, ticks);
    }

    public boolean visible() {
        return widget.isValid() && widget.isVisible();
    }

    public void visible(boolean visible) {
        if (widget.isValid()) widget.setVisible(visible);
    }

    public boolean enabled() {
        return widget.isEnabled();
    }

    public void enabled(boolean enabled) {
        widget.setEnabled(enabled);
    }

    /** Текст подсказки или {@code null}. */
    public String tooltip() {
        return widget.getTooltip();
    }

    public void tooltip(Object text) {
        widget.setTooltip(text == null ? null : String.valueOf(text));
    }

    /** Внутреннее: сам виджет. */
    public Widget handle() {
        return widget;
    }

    private static int clamp(double v) {
        return (int) Math.max(0, Math.min(255, Math.round(v)));
    }

    @Override
    public String toString() {
        return "widget " + (id != null ? id : type());
    }
}
