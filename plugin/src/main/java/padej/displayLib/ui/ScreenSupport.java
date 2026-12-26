package padej.displayLib.ui;

import net.kyori.adventure.key.InvalidKeyException;
import net.kyori.adventure.key.Key;
import net.kyori.adventure.text.Component;
import net.kyori.adventure.text.object.ObjectContents;
import net.kyori.adventure.text.TextComponent;
import net.kyori.adventure.text.format.NamedTextColor;
import net.kyori.adventure.text.format.TextColor;
import org.bukkit.Color;
import org.bukkit.Location;
import org.bukkit.Material;
import org.bukkit.entity.ItemDisplay;
import org.bukkit.entity.TextDisplay;
import org.bukkit.util.Vector;
import org.joml.Vector3f;
import padej.displayLib.DisplayLib;
import padej.displayLib.config.ScreenDefinition;
import padej.displayLib.config.WidgetDefinition;
import padej.displayLib.script.ScriptContext;
import padej.displayLib.ui.widgets.ItemDisplayButtonConfig;
import padej.displayLib.ui.widgets.TextDisplayButtonConfig;
import padej.displayLib.ui.widgets.WidgetPosition;
import padej.displayLib.utils.TransformationUtil;

import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * Общая логика сборки экрана из {@link ScreenDefinition}.
 *
 * <p>Раньше этот код был продублирован в {@link ScreenInstance} и
 * {@link GlobalScreenInstance}; теперь оба типа экранов используют одну реализацию.</p>
 */
public final class ScreenSupport {

    /** Смещение виджетов по глубине относительно фона для избежания Z-fighting */
    static final float WIDGET_DEPTH_OFFSET = 0.001f;

    /** Увеличенное смещение для ItemDisplay виджетов */
    static final float ITEM_WIDGET_DEPTH_OFFSET = 0.01f;

    private static final float[] ZERO = {0.0f, 0.0f, 0.0f};

    private ScreenSupport() {
    }

    // -------------------------------------------------------------------------
    // Позиционирование
    // -------------------------------------------------------------------------

    /** Шаг угла в пакете появления сущности: yaw/pitch передаются байтом (256 значений на 360°). */
    private static final double ANGLE_STEP = 360.0 / 256.0;

    /**
     * Ориентация экрана на сетке углов, которую клиент реально получит.
     *
     * <p>Пакет появления сущности (и трекер обычных сущностей) передаёт yaw/pitch байтом -
     * {@code floor(deg * 256 / 360)}, шаг 1.40625°. Клиент поворачивал сущности на угол с сеткой, а виджеты
     * расставлялись по точному углу: плоскость сущностей отличалась от плоскости раскладки до 1.4° по
     * каждой оси, на экране высотой 2-3 блока это 2-4 см по глубине - больше отступа виджетов от фона
     * (1 см), и нижние/верхние виджеты уходили за фон в зависимости от того, под каким углом открыт экран.
     * Угол округляется до сетки (+ малый запас, чтобы {@code floor} на сервере дал тот же шаг).</p>
     */
    public static float snapAngle(float degrees) {
        long k = Math.round(degrees / ANGLE_STEP);
        return (float) (k * ANGLE_STEP + 0.001);
    }

    /**
     * Перевести локальные координаты экрана (x вправо, y вверх, z в глубину) в мировые.
     *
     * <p>Оси берутся из ориентации самого экрана ({@code screenYaw}, {@code screenPitch} - куда смотрят его
     * сущности, т.е. на зрителя), а не из yaw/pitch точки {@code screenLocation}. Раньше брались из точки:
     * если она была повёрнута иначе, чем сущности (точка без поворота из API или {@code openpublic}, наклонённый
     * экран), виджеты стояли в плоскости, не параллельной фону, и часть из них уходила за фон.</p>
     */
    static Location resolveLocation(Location screenLocation, float screenYaw, float screenPitch, float[] pos, float depthOffset) {
        Location base = screenLocation.clone();
        base.setYaw(screenYaw);
        base.setPitch(screenPitch);
        if (pos == null || pos.length < 3) return base;

        // направление «в экран» (от зрителя): обратное взгляду сущностей
        Vector dir = base.getDirection().multiply(-1);
        Vector right = dir.getCrossProduct(new Vector(0, 1, 0)).normalize();
        Vector up = right.getCrossProduct(dir).normalize();

        base.add(right.multiply(pos[0]));
        base.add(up.multiply(pos[1]));
        base.add(dir.multiply(pos[2] - depthOffset)); // Виджеты ближе к игроку для избежания Z-fighting
        return base;
    }

    // -------------------------------------------------------------------------
    // Конфигурации виджетов
    // -------------------------------------------------------------------------

    static Location backgroundLocation(Location screenLocation, float screenYaw, float screenPitch, ScreenDefinition.BackgroundDefinition bg) {
        float[] p = bg.getPosition() != null ? bg.getPosition() : ZERO;
        return resolveLocation(screenLocation, screenYaw, screenPitch, p, WIDGET_DEPTH_OFFSET);
    }

    static TextDisplayButtonConfig backgroundConfig(ScreenDefinition.BackgroundDefinition bg) {
        int[] c = bg.getColor();
        float[] s = bg.getScale();
        float[] tr = bg.getTranslation() != null ? bg.getTranslation() : ZERO;

        Component text = Component.text(bg.getText());
        Color color = Color.fromRGB(c[0], c[1], c[2]);

        // Якорь: сдвигаем фон так, чтобы точка (ax, ay) его прямоугольника оказалась в начале координат.
        // Размер фона в блоках: ширина (k + 1) px, высота lines·10 px, пиксель = 1/40, затем scale.
        float[] a = bg.getAnchor();
        int[] size = padej.displayLib.ui.widgets.TextDisplayButtonWidget.estimateSize(text);
        float widthBlocks = (size[0] + 1) / 40.0f * s[0];
        float heightBlocks = size[1] * 10 / 40.0f * s[1];
        float ax = -(a[0] - 0.5f) * widthBlocks, ay = -a[1] * heightBlocks;
        float[] trAnchored = {tr[0] + ax, tr[1] + ay, tr[2]};

        return new TextDisplayButtonConfig(text, text, null) // фон не кликабелен
                .setScale(s[0], s[1], s[2])
                .setBackgroundColor(color)
                .setBackgroundAlpha(bg.getAlpha())
                .setHoveredBackgroundColor(color)           // тот же цвет при наведении
                .setHoveredBackgroundAlpha(bg.getAlpha())
                .setTolerance(0.0, 0.0)                     // нулевая зона наведения
                .setPosition(new WidgetPosition(0, 0, 0))
                .setRotation(bg.getRotation())
                .setTranslation(TransformationUtil.createAlignedTranslation(s[0], trAnchored));
    }

    /**
     * @param onClick            действие по клику или null
     * @param withHoverAnimation применять ли hoverAnimation из YAML (для публичных экранов отключено)
     */
    static TextDisplayButtonConfig textConfig(WidgetDefinition def, Runnable onClick, boolean withHoverAnimation, boolean interactive) {
        int[] bg = def.getBackgroundColor();
        int[] hbg = def.getHoveredBackgroundColor();
        float[] s = def.getScale();
        float[] t = def.getTolerance();
        float[] tr = def.getTranslation();

        // Текст - обычная строка или форматированные сегменты; у SPRITE_BUTTON - спрайт из атласа;
        // с кадрами анимации - первый кадр
        Component textComponent;
        if (def.getType() == WidgetDefinition.WidgetType.SPRITE_BUTTON && def.getPlayer() != null) {
            textComponent = headComponent(def.getPlayer(), def.isHat(), def.getSpriteColor() != null ? parseColor(def.getSpriteColor()) : null);
        } else if (def.getType() == WidgetDefinition.WidgetType.SPRITE_BUTTON) {
            textComponent = spriteComponent(def.getAtlas(), def.getSprite(), def.getSpriteColor() != null ? parseColor(def.getSpriteColor()) : null);
        } else if (def.getFrames() != null) {
            textComponent = parseFormattedText(def.getFrames().get(0));
        } else if (def.getFormattedText() != null) {
            textComponent = parseFormattedText(def.getFormattedText());
        } else {
            textComponent = Component.text(def.getText() != null ? def.getText() : "");
        }

        Component hoveredTextComponent;
        if (def.getType() == WidgetDefinition.WidgetType.SPRITE_BUTTON && def.getPlayer() != null) {
            TextColor hc = def.getHoveredSpriteColor() != null ? parseColor(def.getHoveredSpriteColor())
                    : def.getSpriteColor() != null ? parseColor(def.getSpriteColor()) : null;
            hoveredTextComponent = def.getHoveredPlayer() != null || def.getHoveredSpriteColor() != null
                    ? headComponent(def.getHoveredPlayer() != null ? def.getHoveredPlayer() : def.getPlayer(), def.isHat(), hc) : textComponent;
        } else if (def.getType() == WidgetDefinition.WidgetType.SPRITE_BUTTON) {
            TextColor hc = def.getHoveredSpriteColor() != null ? parseColor(def.getHoveredSpriteColor())
                    : def.getSpriteColor() != null ? parseColor(def.getSpriteColor()) : null;
            hoveredTextComponent = def.getHoveredSprite() != null || def.getHoveredSpriteColor() != null
                    ? spriteComponent(def.getAtlas(), def.getHoveredSprite() != null ? def.getHoveredSprite() : def.getSprite(), hc) : textComponent;
        } else if (withHoverAnimation && def.getHoveredFrames() != null) {
            hoveredTextComponent = parseFormattedText(def.getHoveredFrames().get(0));
        } else if (def.getFormattedHoveredText() != null) {
            hoveredTextComponent = parseFormattedText(def.getFormattedHoveredText());
        } else if (def.getHoveredText() != null && !def.getHoveredText().isEmpty()) {
            hoveredTextComponent = Component.text(def.getHoveredText());
        } else {
            hoveredTextComponent = textComponent; // обычный текст как fallback
        }

        TextDisplayButtonConfig cfg = new TextDisplayButtonConfig(textComponent, hoveredTextComponent, onClick)
                .setScale(s[0], s[1], s[2])
                .setTolerance(t[0], t[1])
                .setTranslation(new Vector3f(tr[0], tr[1], tr[2]))
                .setRotation(def.getRotationXYZ())
                .setLineWidth(def.getLineWidth())
                .setBackgroundColor(Color.fromRGB(bg[0], bg[1], bg[2]))
                .setBackgroundAlpha(def.getBackgroundAlpha())
                .setHoveredBackgroundColor(Color.fromRGB(hbg[0], hbg[1], hbg[2]))
                .setHoveredBackgroundAlpha(def.getHoveredBackgroundAlpha())
                .setTextAlignment(convertAlignment(def.getAlignment()))
                .setInteractive(interactive)
                .setPosition(new WidgetPosition(0, 0, 0)); // позиция уже вычислена в resolveLocation()

        if (def.getTooltip() != null) {
            cfg.setTooltip(parseFormattedText(def.getTooltip()));
            cfg.setTooltipDelay(def.getTooltipDelay());
        }

        if (def.isShadow()) cfg.enableTextShadow();
        if (withHoverAnimation && def.getHoverAnimation() != null) {
            cfg.setHoverAnimation(def.getHoverAnimation());
        }
        cfg.setClickSound(def.getClickSound());
        cfg.setHoverSound(def.getHoverSound());

        // Кадры текстовой анимации: text/hoveredText = первый кадр, дальше тикает TextDisplayButtonWidget.tickFrames
        if (def.getFrames() != null && def.getType() != WidgetDefinition.WidgetType.SPRITE_BUTTON) {
            cfg.setFrames(frameComponents(def.getFrames()), def.getFrameInterval());
        }
        if (withHoverAnimation && def.getHoveredFrames() != null && def.getType() != WidgetDefinition.WidgetType.SPRITE_BUTTON) {
            cfg.setHoveredFrames(frameComponents(def.getHoveredFrames()), def.getHoveredFrameInterval());
        }

        return cfg;
    }

    /**
     * @param onClick            действие по клику или null
     * @param withHoverAnimation применять ли hoverAnimation из YAML (для публичных экранов отключено)
     */
    static ItemDisplayButtonConfig itemConfig(WidgetDefinition def, Runnable onClick, boolean withHoverAnimation, boolean interactive) {
        float[] s = def.getScale();
        float[] t = def.getTolerance();
        float[] tr = def.getTranslation();

        var item = def.getItemStack();
        Material material = item == null ? parseItemMaterial(def.getMaterial()) : item.getType();
        ItemDisplayButtonConfig cfg = new ItemDisplayButtonConfig(material, onClick)
                .setScale(s[0], s[1], s[2])
                .setTolerance(t[0], t[1])
                .setTranslation(new Vector3f(tr[0], tr[1], tr[2]))
                .setRotation(def.getRotationXYZ())
                .setGlowOnHover(def.isGlowOnHover())
                .setDisplayTransform(ItemDisplay.ItemDisplayTransform.GUI)
                .setInteractive(interactive)
                .setPosition(new WidgetPosition(0, 0, 0)); // позиция уже вычислена в resolveLocation()

        if (item != null) cfg.setItemStack(item);

        if (def.getGlowColor() != null) {
            int[] gc = def.getGlowColor();
            cfg.setGlowColor(Color.fromRGB(gc[0], gc[1], gc[2]));
        }

        if (def.getTooltip() != null) {
            cfg.setTooltip(parseFormattedText(def.getTooltip()))
                    .setTooltipDelay(def.getTooltipDelay());
        }

        if (withHoverAnimation && def.getHoverAnimation() != null) {
            cfg.setHoverAnimation(def.getHoverAnimation());
        }
        cfg.setClickSound(def.getClickSound());
        cfg.setHoverSound(def.getHoverSound());

        return cfg;
    }

    /** Кадры анимации (строки или массивы сегментов) → компоненты. */
    public static Component[] frameComponents(java.util.List<?> frames) {
        Component[] out = new Component[frames.size()];
        for (int i = 0; i < out.length; i++) out[i] = parseFormattedText(frames.get(i));
        return out;
    }

    /** Есть ли у виджета действие по клику, отличное от NONE. */
    static boolean hasClickAction(WidgetDefinition def) {
        return def.getOnClick() != null
                && def.getOnClick().getAction() != WidgetDefinition.ClickAction.ActionType.NONE;
    }

    /**
     * Сделает ли клик по виджету что-нибудь на самом деле: действие задано, а для {@code RUN_SCRIPT}
     * функция есть в скрипте и её тело не пустое. {@code void f(dyn w, dyn p) {}} - считается «ничего».
     *
     * @param publicScreen на публичном экране SWITCH_SCREEN и CLOSE_SCREEN не работают
     */
    static boolean clickDoesSomething(WidgetDefinition def, ScriptContext scripts, boolean publicScreen, java.util.logging.Logger log, String screenId) {
        if (!hasClickAction(def)) return false;
        WidgetDefinition.ClickAction action = def.getOnClick();
        switch (action.getAction()) {
            case SWITCH_SCREEN -> { return !publicScreen && action.getTarget() != null; }
            case CLOSE_SCREEN -> { return !publicScreen; }
            case RUN_SCRIPT -> {
                String fn = action.getFunction();
                if (scripts == null || !scripts.hasScript()) {
                    if (log != null) log.warning("Screen " + screenId + ": widget '" + def.getId() + "' has onClick \"" + fn + "\" but the screen has no script");
                    return false;
                }
                if (fn == null || !scripts.getScript().hasFunction(fn)) {
                    if (log != null) log.warning("Screen " + screenId + ": function '" + fn + "' for widget '" + def.getId() + "' not found in " + scripts.getScript().file());
                    return false;
                }
                return !scripts.getScript().isEmptyFunction(fn);
            }
            default -> { return false; }
        }
    }

    /**
     * Нужно ли виджету вообще следить за взглядом: есть рабочий клик или видимая реакция на наведение.
     * Статически не тикаемые виджеты ({@link padej.displayLib.config.ScreenAnalyzer}, список при загрузке
     * экрана) отсеиваются сразу; для остальных решает проверка клика с настоящим скриптом.
     */
    static boolean isInteractive(WidgetDefinition def, boolean clickable, boolean withHoverAnimation) {
        if (def.isInert()) return false;
        if (clickable) return true;
        return padej.displayLib.config.ScreenAnalyzer.hasHoverVisual(def, withHoverAnimation);
    }

    // -------------------------------------------------------------------------
    // Разбор значений из YAML
    // -------------------------------------------------------------------------

    static Material parseItemMaterial(String name) {
        try {
            String materialName = name.toUpperCase(Locale.ROOT);
            // Handle common material name variations
            if ("CARROTS".equals(materialName)) {
                materialName = "CARROT";
            }
            Material material = Material.valueOf(materialName);
            // Verify the material is actually an item
            if (!material.isItem()) {
                DisplayLib.getInstance().getLogger().warning("Material " + materialName + " is not an item, using STONE instead");
                return Material.STONE;
            }
            return material;
        } catch (Exception e) {
            DisplayLib.getInstance().getLogger().warning("Invalid material: " + name + ", using STONE instead. Error: " + e.getMessage());
            return Material.STONE;
        }
    }

    /**
     * Конвертирует наш TextAlignment в Bukkit TextDisplay.TextAlignment
     */
    static TextDisplay.TextAlignment convertAlignment(WidgetDefinition.TextAlignment alignment) {
        if (alignment == null) {
            return TextDisplay.TextAlignment.CENTER;
        }

        return switch (alignment) {
            case LEFT -> TextDisplay.TextAlignment.LEFT;
            case CENTERED -> TextDisplay.TextAlignment.CENTER;
            case RIGHT -> TextDisplay.TextAlignment.RIGHT;
        };
    }

    /**
     * Парсит форматированный текст из YAML конфигурации в Adventure Component.
     *
     * <p>Поддерживает два формата:</p>
     * <ul>
     * <li><b>Простая строка:</b> возвращает Component.text(строка)</li>
     * <li><b>Массив объектов:</b> обрабатывает каждый объект с полями text и color</li>
     * </ul>
     *
     * <p>Поддерживаемые поля в объектах:</p>
     * <ul>
     * <li><b>text</b> - текст компонента (обязательное)</li>
     * <li><b>color</b> - цвет текста (hex "#FF0000" или именованный "red", "blue" и т.д.)</li>
     * </ul>
     *
     * @param formattedText объект из YAML (String или List&lt;Map&gt;)
     * @return Adventure Component для отображения
     */
    public static Component parseFormattedText(Object formattedText) {
        if (formattedText == null) {
            return Component.empty();
        }

        if (formattedText instanceof String string) {
            return Component.text(string);
        }

        if (!(formattedText instanceof List<?> textParts)) {
            return Component.text(formattedText.toString());
        }

        // Корень - явный белый: сегменты без цвета всегда белые, цвет соседнего сегмента не «протекает»
        TextComponent.Builder builder = Component.text().color(NamedTextColor.WHITE);

        for (Object part : textParts) {
            if (part instanceof String string) {
                // Простая строка без форматирования
                builder.append(Component.text(string));
            } else if (part instanceof Map<?, ?> partMap) {
                Object player = partMap.get("player");
                if (player != null) {
                    // Сегмент-голова: {player: "Steve", hat: true} - объект player (клиент 1.21.9+), квадрат 8×8 как спрайт
                    Object hat = partMap.get("hat");
                    Object headColor = partMap.get("color");
                    builder.append(headComponent(player.toString(), hat == null || !"false".equalsIgnoreCase(hat.toString()),
                            headColor != null ? parseColor(headColor.toString()) : null));
                    continue;
                }
                Object sprite = partMap.get("sprite");
                if (sprite != null) {
                    // Сегмент-спрайт: {sprite: "item/iron_ingot"} или {atlas: "minecraft:items", sprite: "..."}
                    Object atlas = partMap.get("atlas");
                    Object spriteColor = partMap.get("color");
                    builder.append(spriteComponent(atlas != null ? atlas.toString() : null, sprite.toString(),
                            spriteColor != null ? parseColor(spriteColor.toString()) : null));
                    continue;
                }
                // Объект с форматированием - поддерживаем только text и color
                Object text = partMap.get("text");
                TextComponent.Builder partBuilder = Component.text().content(text != null ? text.toString() : "");

                Object color = partMap.get("color");
                if (color != null) {
                    TextColor parsed = parseColor(color.toString());
                    if (parsed != null) {
                        partBuilder.color(parsed);
                    }
                }

                builder.append(partBuilder.build());
            }
        }

        return builder.build();
    }

    /**
     * Компонент-объект со спрайтом атласа (клиент 1.21.9+): в тексте рисуется квадратом 8×8 пикселей.
     *
     * <p>Имя спрайта - путь к png внутри папки атласа: items/blocks - {@code item/apple}, {@code block/stone};
     * gui - {@code hud/heart/full}; mob_effects - {@code speed}; particles - {@code heart}. Если атлас не задан,
     * берётся клиентский дефолт {@code minecraft:blocks} (он собран из {@code block/} и {@code item/}, так что
     * {@code item/iron_ingot} в нём есть - ровно как в tellraw без atlas); голое имя ({@code mace},
     * {@code bricks}, {@code speed}) дополняется само: предмет → {@code item/mace}, блок → {@code block/bricks},
     * эффект → {@code mob_effect/speed} в gui (атлас {@code minecraft:mob_effects} переводится туда же).
     * Неверный ключ не роняет экран - вместо спрайта получится обычный текст с его именем.</p>
     *
     * <p>Цвет у спрайта задаётся явно белым, чтобы он не наследовал цвет соседнего сегмента.</p>
     */
    public static Component spriteComponent(String atlas, String sprite) {
        return spriteComponent(atlas, sprite, null);
    }

    /**
     * Спрайт с тинтом: клиент умножает текстуру на цвет стиля, как у букв. {@code color == null} - без своего
     * цвета: наследует цвет родителя (у текста сегментами корень - явный белый, так что соседние сегменты не
     * протекают), и тогда его, как и буквы, красит цвет всего текста - например, цвет частицы.
     */
    public static Component spriteComponent(String atlas, String sprite, TextColor color) {
        if (sprite == null || sprite.isBlank()) return Component.empty();
        String[] resolved = resolveSprite(atlas, sprite);
        try {
            Component c = Component.object(ObjectContents.sprite(Key.key(resolved[0]), Key.key(resolved[1])));
            return color != null ? c.color(color) : c;
        } catch (InvalidKeyException e) {
            return Component.text("[" + sprite + "]");
        }
    }

    /**
     * Голова игрока в тексте - {@code {"type":"object","object":"player","player":"Steve"}} (клиент 1.21.9+):
     * текстуру клиент берёт по нику сам (профиль с сервера не передаётся). {@code hat} - слой шапки скина.
     */
    public static Component headComponent(String player, boolean hat, TextColor color) {
        if (player == null || player.isBlank()) return Component.empty();
        Component c = Component.object(ObjectContents.playerHead().name(player.trim()).hat(hat).build());
        return color != null ? c.color(color) : c;
    }

    /** {atlas, sprite} с подставленными атласом и папкой (см. {@link #spriteComponent}). */
    static String[] resolveSprite(String atlas, String sprite) {
        String name = sprite.trim();
        if (name.startsWith("minecraft:")) name = name.substring("minecraft:".length());
        if (name.endsWith(".png")) name = name.substring(0, name.length() - 4);
        String a = atlas != null && !atlas.isBlank() ? atlas.trim() : null;
        if (a != null && !a.contains(":")) a = "minecraft:" + a;

        // Иконки эффектов живут в атласе gui под префиксом mob_effect/ (atlases/gui.json);
        // отдельного текстового атласа minecraft:mob_effects у клиента нет - переводим
        if ("minecraft:mob_effects".equals(a)) {
            a = "minecraft:gui";
            if (!name.startsWith("mob_effect/")) name = "mob_effect/" + name;
        }
        if (!name.contains("/")) {
            if (a == null || a.equals("minecraft:items") || a.equals("minecraft:blocks")) {
                // атлас blocks у клиента собран из block/ И item/, поэтому для обоих подходит он же
                Material m = Material.matchMaterial(name);
                if (m != null && m.isItem() && !m.isBlock()) return new String[]{a != null ? a : "minecraft:blocks", "item/" + name};
                if (m != null && m.isBlock()) return new String[]{a != null ? a : "minecraft:blocks", "block/" + name};
            }
            if (a == null) {
                if (org.bukkit.Registry.EFFECT.get(org.bukkit.NamespacedKey.minecraft(name)) != null) {
                    return new String[]{"minecraft:gui", "mob_effect/" + name};
                }
            }
        }
        // без атласа - как у tellraw: minecraft:blocks (в нём и block/..., и item/...)
        if (a == null) a = "minecraft:blocks";
        return new String[]{a, name};
    }

    /** Цвет по hex-строке ("#FFD700") или имени ("green"); null, если не распознан. */
    /** Цвет текста по имени ({@code "gold"}) или hex ({@code "#FFD700"}); null - не распознан. */
    public static TextColor parseColorPublic(String color) {
        return color == null ? null : parseColor(color);
    }

    private static TextColor parseColor(String color) {
        if (color.startsWith("#")) {
            return TextColor.fromHexString(color);
        }
        return NamedTextColor.NAMES.value(color.toLowerCase(Locale.ROOT));
    }
}
