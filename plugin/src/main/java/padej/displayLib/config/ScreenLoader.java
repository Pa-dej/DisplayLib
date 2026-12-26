package padej.displayLib.config;

import io.papermc.paper.registry.RegistryAccess;
import io.papermc.paper.registry.RegistryKey;
import org.bukkit.Bukkit;
import padej.displayLib.ui.WidgetRotation;

import me.padej.jumper.interp.Config;
import me.padej.jumper.parser.ParseError;
import me.padej.jumper.runtime.JTable;
import me.padej.jumper.runtime.JmpError;
import padej.displayLib.DisplayLib;
import padej.displayLib.pack.ContentPack;
import padej.displayLib.pack.ContentPacks;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.logging.Level;

import static padej.displayLib.config.JmcValues.*;

/**
 * Загрузчик экранов из конфигов Jumper ({@code screens/*.jmc}).
 *
 * <p>Файл читается через {@link Config#load(Path)}: это язык скриптов, урезанный до того,
 * что нужно конфигу - значения, переменные, выражения, таблицы и массивы, {@code if}/{@code else},
 * тернарный оператор. Без циклов, функций, {@code import} и без Java: файл выполняется под
 * пустой политикой доступа, так что экран - это данные, а не код. Переменные верхнего уровня
 * и есть конфиг; файл может вместо этого закончиться {@code return { ... };}.</p>
 *
 * <p>Имена полей - camelCase ({@code tickRate}, {@code screenType}); snake_case из прежних
 * YAML-файлов ({@code tick_rate}) тоже принимается. Строки-перечисления ({@code "PRIVATE"},
 * {@code "TEXT_BUTTON"}) не зависят от регистра.</p>
 */
public class ScreenLoader {
    public static final String EXTENSION = ".jmc";

    private final DisplayLib plugin;
    /** Набор, файл которого сейчас разбирается (основной поток) */
    private ContentPack loading;

    public ScreenLoader(DisplayLib plugin) {
        this.plugin = plugin;
    }

    /**
     * Загрузить все экраны из папки screens (рекурсивно)
     */
    public Map<String, ScreenDefinition> loadAllScreens() {
        return loadAllScreens(ContentPacks.main());
    }

    /** Загрузить все экраны из {@code screens/} набора (рекурсивно). */
    public Map<String, ScreenDefinition> loadAllScreens(ContentPack pack) {
        Map<String, ScreenDefinition> screens = new HashMap<>();
        Path screensDirectory = pack.screens();

        try {
            if (!Files.exists(screensDirectory)) {
                return screens;
            }

            // Files.walk держит открытые дескрипторы каталогов, пока поток не закрыт
            try (java.util.stream.Stream<Path> files = Files.walk(screensDirectory)) {
                files.filter(path -> path.toString().endsWith(EXTENSION))
                        .sorted()
                        .forEach(path -> {
                            ScreenDefinition screen = loadScreenFromFile(pack, path);
                            if (screen != null) {
                                ScreenDefinition previous = screens.put(screen.getId(), screen);
                                if (previous != null) {
                                    plugin.getLogger().warning("Duplicate screen id '" + screen.getId()
                                            + "' in " + pack.describe(path) + ": the later file wins");
                                }
                            }
                        });
            }
        } catch (IOException e) {
            plugin.getLogger().log(Level.SEVERE, "Failed to load screens", e);
        }

        return screens;
    }

    /**
     * Загрузить экран из файла {@code <fileId>.jmc}
     */
    public ScreenDefinition loadScreen(ContentPack pack, String fileId) {
        Path screenFile = pack.screens().resolve(fileId + EXTENSION);
        if (Files.exists(screenFile)) {
            return loadScreenFromFile(pack, screenFile);
        }
        return null;
    }

    /** Экран из файла, как из набора DisplayLib. */
    public ScreenDefinition loadScreenFromFile(Path file) {
        return loadScreenFromFile(ContentPacks.main(), file);
    }

    /** Экран из файла набора {@code pack}: скрипт экрана ищется в его {@code scripts/}. */
    public ScreenDefinition loadScreenFromFile(ContentPack pack, Path file) {
        ContentPack previous = loading;
        loading = pack;
        try {
            return readScreen(file);
        } finally {
            loading = previous;
        }
    }

    /**
     * Загрузить экран из файла.
     *
     * @return определение экрана или null, если файл не читается (причина в логе)
     */
    private ScreenDefinition readScreen(Path file) {
        Object data;
        try {
            data = Config.load(file);
        } catch (ParseError e) {
            plugin.getLogger().warning("Screen " + file.getFileName() + " does not parse ("
                    + e.line + ":" + e.col + "): " + e.getMessage());
            return null;
        } catch (JmpError e) {
            plugin.getLogger().warning("Screen " + file.getFileName() + " failed at line "
                    + e.line() + ": " + e.message());
            return null;
        } catch (IOException | RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Failed to read screen " + file, e);
            return null;
        }

        if (!(data instanceof JTable table)) {
            plugin.getLogger().warning("Screen " + file.getFileName() + ": expected top-level variables or return { ... }, got "
                    + (data == null ? "nothing" : data.getClass().getSimpleName()));
            return null;
        }

        try {
            return parseScreen(table, file);
        } catch (RuntimeException e) {
            plugin.getLogger().log(Level.WARNING, "Error in screen " + file.getFileName(), e);
            return null;
        }
    }

    private ScreenDefinition parseScreen(JTable data, Path file) {
        ScreenDefinition screen = new ScreenDefinition();
        screen.setPack(loading);

        String id = str(data, "id");
        if (id == null || id.isBlank()) {
            String fileName = file.getFileName().toString();
            id = fileName.substring(0, fileName.length() - EXTENSION.length());
        }
        screen.setId(id);

        Integer tickRate = integer(data, "tickRate", "tick_rate");
        if (tickRate != null) screen.setTickRate(tickRate);

        String typeStr = str(data, "screenType", "screen_type", "type");
        if (typeStr != null) {
            ScreenDefinition.ScreenType type = enumValue(ScreenDefinition.ScreenType.class, typeStr);
            if (type == null) {
                plugin.getLogger().warning("Invalid screenType '" + typeStr + "' in " + file.getFileName() + ", using PRIVATE");
                type = ScreenDefinition.ScreenType.PRIVATE;
            }
            screen.setScreenType(type);
        }

        Double radius = number(data, "interactionRadius", "interaction_radius");
        if (radius != null) screen.setInteractionRadius(radius);

        Integer rangeCheck = integer(data, "rangeCheckInterval", "range_check_interval");
        if (rangeCheck != null) screen.setRangeCheckInterval(rangeCheck);

        Double closeDistance = number(data, "closeDistance", "close_distance");
        if (closeDistance != null) screen.setCloseDistance(closeDistance);

        JTable bgData = table(data, "background");
        if (bgData != null) {
            screen.setBackground(parseBackground(bgData));
        }

        // morph: true | 10 | { enabled, duration, steps }
        Object morphRaw = get(data, "morph");
        if (morphRaw != null) screen.setMorph(parseMorph(morphRaw, file));

        // script: "file.jmp"  (также принимается прежняя форма scripts: { file: "..." })
        String script = str(data, "script");
        if (script == null) {
            JTable scripts = table(data, "scripts");
            if (scripts != null) script = str(scripts, "file");
        }
        if (script != null && !script.isBlank()) {
            screen.setScript(script.trim());
        } else {
            // по умолчанию - scripts/<id>.jmp, если такой файл есть (как в редакторе)
            java.nio.file.Path def = (loading != null ? loading.scripts() : plugin.getDataFolder().toPath().resolve("scripts")).resolve(screen.getId() + ".jmp");
            if (java.nio.file.Files.isRegularFile(def)) screen.setScript(screen.getId() + ".jmp");
        }

        List<?> widgetsData = list(data, "widgets");
        if (widgetsData != null) {
            List<WidgetDefinition> widgets = new ArrayList<>(widgetsData.size());
            int index = 0;
            for (Object item : widgetsData) {
                index++;
                if (item instanceof JTable widgetTable) {
                    WidgetDefinition widget = parseWidget(widgetTable, file, index);
                    if (widget != null) widgets.add(widget);
                } else {
                    plugin.getLogger().warning("Screen " + file.getFileName() + ": widget #" + index + " is not a table");
                }
            }
            screen.setWidgets(widgets);
        }

        return screen;
    }

    private ScreenDefinition.Morph parseMorph(Object raw, Path file) {
        ScreenDefinition.Morph morph = new ScreenDefinition.Morph();
        if (raw instanceof Boolean b) {
            morph.setEnabled(b);
        } else if (raw instanceof Number n) {
            morph.setEnabled(n.intValue() > 0);
            if (n.intValue() > 0) morph.setDuration(n.intValue());
        } else if (raw instanceof JTable t) {
            Boolean enabled = bool(t, "enabled");
            morph.setEnabled(enabled == null || enabled); // таблица без enabled = включено
            Integer duration = integer(t, "duration", "ticks");
            if (duration != null) morph.setDuration(duration);
            Integer steps = integer(t, "steps");
            if (steps != null) morph.setSteps(steps);
        } else {
            plugin.getLogger().warning("Screen " + file.getFileName() + ": morph must be boolean, number or table");
        }
        return morph;
    }

    private ScreenDefinition.BackgroundDefinition parseBackground(JTable data) {
        ScreenDefinition.BackgroundDefinition bg = new ScreenDefinition.BackgroundDefinition();

        int[] color = ints(data, 3, "color");
        if (color != null) bg.setColor(color);

        Integer alpha = integer(data, "alpha");
        if (alpha != null) bg.setAlpha(alpha);

        float[] scale = floats(data, 3, "scale");
        if (scale != null) bg.setScale(scale);

        float[] position = floats(data, 3, "position");
        if (position != null) bg.setPosition(position);

        String text = str(data, "text");
        if (text != null) bg.setText(text);

        float[] translation = floats(data, 3, "translation");
        if (translation != null) bg.setTranslation(translation);
        float[] rotation = floats(data, 3, "rotation");
        if (rotation != null) bg.setRotation(new WidgetRotation(rotation[0], rotation[1], rotation[2]));

        // anchor: "CENTER" | [0.5, 0.5] - какая точка фона стоит в начале координат экрана
        Object anchorRaw = get(data, "anchor", "pivot", "origin");
        if (anchorRaw instanceof String name) {
            float[] preset = ScreenDefinition.BackgroundDefinition.anchorPreset(name);
            if (preset != null) bg.setAnchor(preset);
            else plugin.getLogger().warning("Unknown background anchor '" + name + "', using BOTTOM");
        } else if (anchorRaw != null) {
            float[] anchor = floats(data, 2, "anchor", "pivot", "origin");
            if (anchor != null) bg.setAnchor(anchor);
        }

        return bg;
    }

    /**
     * Папка экранов
     */
    public Path getScreensDirectory() {
        ContentPack main = ContentPacks.main();
        return main != null ? main.screens() : plugin.getDataFolder().toPath().resolve("screens");
    }

    /**
     * Разбор виджета.
     *
     * <p>Текстовые поля ({@code text}, {@code hoveredText}, {@code tooltip}, ...) принимают
     * строку или массив сегментов {@code { text, color }}; массив приводится к обычным
     * спискам и картам Java для общего разборщика форматированного текста.</p>
     *
     * @return определение виджета или null при ошибке
     */
    private WidgetDefinition parseWidget(JTable data, Path file, int index) {
        WidgetDefinition widget = new WidgetDefinition();
        String where = file.getFileName() + ", widget #" + index;

        widget.setId(str(data, "id"));

        String typeStr = str(data, "type");
        WidgetDefinition.WidgetType type = enumValue(WidgetDefinition.WidgetType.class, typeStr);
        if (type == null) {
            // Тип можно не писать: предмет есть - предметная кнопка, иначе текстовая
            if (typeStr != null) {
                plugin.getLogger().warning(where + ": invalid widget type '" + typeStr + "'");
                return null;
            }
            type = has(data, "material") ? WidgetDefinition.WidgetType.ITEM_BUTTON
                    : has(data, "sprite", "player", "head") ? WidgetDefinition.WidgetType.SPRITE_BUTTON
                    : WidgetDefinition.WidgetType.TEXT_BUTTON;
        }
        widget.setType(type);

        // Текстовые поля (строка или массив сегментов)
        Object text = get(data, "text");
        if (text instanceof String s) {
            widget.setText(s);
        } else if (text != null) {
            widget.setFormattedText(toJava(text));
        }

        Object hoveredText = get(data, "hoveredText", "hovered_text");
        if (hoveredText instanceof String s) {
            widget.setHoveredText(s);
        } else if (hoveredText != null) {
            widget.setFormattedHoveredText(toJava(hoveredText));
        }

        // Кадры текстовой анимации: frames: ["a", "b", [ {text, color} ]], frameInterval: 10
        List<?> frames = list(data, "frames");
        if (frames != null) {
            java.util.List<Object> out = new ArrayList<>(frames.size());
            for (Object f : frames) out.add(toJava(f));
            widget.setFrames(out);
        }
        Integer frameInterval = integer(data, "frameInterval", "frame_interval");
        if (frameInterval != null) widget.setFrameInterval(frameInterval);
        List<?> hoveredFrames = list(data, "hoveredFrames", "hovered_frames");
        if (hoveredFrames != null) {
            java.util.List<Object> out = new ArrayList<>(hoveredFrames.size());
            for (Object f : hoveredFrames) out.add(toJava(f));
            widget.setHoveredFrames(out);
        }
        Integer hoveredFrameInterval = integer(data, "hoveredFrameInterval", "hovered_frame_interval");
        if (hoveredFrameInterval != null) widget.setHoveredFrameInterval(hoveredFrameInterval);

        Object formattedText = get(data, "formattedText", "formatted_text");
        if (formattedText != null) widget.setFormattedText(toJava(formattedText));

        Object formattedHoveredText = get(data, "formattedHoveredText", "formatted_hovered_text");
        if (formattedHoveredText != null) widget.setFormattedHoveredText(toJava(formattedHoveredText));

        String material = str(data, "material");
        if (material != null) {
            material = material.trim();
            int bracket = material.indexOf('[');
            String base = (bracket < 0 ? material : material.substring(0, bracket)).trim().toUpperCase(java.util.Locale.ROOT);
            widget.setMaterial(base.startsWith("MINECRAFT:") ? base.substring(10) : base);
            if (type == WidgetDefinition.WidgetType.ITEM_BUTTON && (bracket >= 0 || has(data, "meta"))) {
                try {
                    String argument = ItemComponents.argument(material, get(data, "meta"),
                            key -> RegistryAccess.registryAccess().getRegistry(RegistryKey.ENCHANTMENT).get(key) != null,
                            message -> plugin.getLogger().warning(where + ": " + message));
                    widget.setItemStack(Bukkit.getItemFactory().createItemStack(argument));
                } catch (IllegalArgumentException ex) {
                    plugin.getLogger().warning(where + " (" + widget.getId() + "): invalid item components, using "
                            + widget.getMaterial() + " without meta: " + ex.getMessage());
                }
            }
        }

        String sprite = str(data, "sprite");
        if (sprite != null) widget.setSprite(sprite.trim());
        String atlas = str(data, "atlas");
        if (atlas != null) widget.setAtlas(atlas.trim());
        String player = str(data, "player", "head");
        if (player != null && !player.isBlank()) widget.setPlayer(player.trim());
        String hoveredPlayer = str(data, "hoveredPlayer", "hovered_player", "hoveredHead", "hovered_head");
        if (hoveredPlayer != null && !hoveredPlayer.isBlank()) widget.setHoveredPlayer(hoveredPlayer.trim());
        Boolean hat = bool(data, "hat");
        if (hat != null) widget.setHat(hat);
        String hoveredSprite = str(data, "hoveredSprite", "hovered_sprite");
        if (hoveredSprite != null) widget.setHoveredSprite(hoveredSprite.trim());
        // тинт спрайта: color / spriteColor, hoveredColor / hoveredSpriteColor (имя или hex, как у текста)
        String spriteColor = str(data, "spriteColor", "sprite_color", "color");
        if (spriteColor != null) widget.setSpriteColor(spriteColor.trim());
        String hoveredSpriteColor = str(data, "hoveredSpriteColor", "hovered_sprite_color", "hoveredColor", "hovered_color");
        if (hoveredSpriteColor != null) widget.setHoveredSpriteColor(hoveredSpriteColor.trim());
        if (type == WidgetDefinition.WidgetType.SPRITE_BUTTON && widget.getSprite() == null) {
            plugin.getLogger().warning(where + ": SPRITE_BUTTON without 'sprite'");
        }

        Boolean shadow = bool(data, "shadow", "textShadow", "text_shadow");
        if (shadow != null) widget.setShadow(shadow);

        Boolean glowOnHover = bool(data, "glowOnHover", "glow_on_hover");
        if (glowOnHover != null) widget.setGlowOnHover(glowOnHover);

        int[] glowColor = ints(data, 3, "glowColor", "glow_color");
        if (glowColor != null) widget.setGlowColor(glowColor);

        float[] position = floats(data, 3, "position");
        if (position != null) widget.setPosition(position);

        float[] scale = floats(data, 3, "scale");
        if (scale != null) widget.setScale(scale);

        float[] tolerance = floats(data, 2, "tolerance");
        if (tolerance != null) widget.setTolerance(tolerance);

        float[] translation = floats(data, 3, "translation");
        if (translation != null) widget.setTranslation(translation);

        Integer lineWidth = integer(data, "lineWidth", "line_width");
        if (lineWidth != null && lineWidth > 0) widget.setLineWidth(lineWidth);

        parseWidgetRotation(data, widget);

        SoundSpec defClick = new SoundSpec(org.bukkit.Sound.UI_BUTTON_CLICK, 0.5f, 1.0f);
        SoundSpec click = SoundSpec.parse(JmcValues.toJava(get(data, "clickSound", "click_sound", "sound")), defClick, m -> plugin.getLogger().warning(where + ": " + m));
        if (click != null) widget.setClickSound(click);
        SoundSpec hover = SoundSpec.parse(JmcValues.toJava(get(data, "hoverSound", "hover_sound")), new SoundSpec(org.bukkit.Sound.UI_BUTTON_CLICK, 0.3f, 1.6f), m -> plugin.getLogger().warning(where + ": " + m));
        if (hover != null) widget.setHoverSound(hover);

        int[] backgroundColor = ints(data, 3, "backgroundColor", "background_color");
        if (backgroundColor != null) widget.setBackgroundColor(backgroundColor);

        int[] hoveredBackgroundColor = ints(data, 3, "hoveredBackgroundColor", "hovered_background_color");
        if (hoveredBackgroundColor != null) widget.setHoveredBackgroundColor(hoveredBackgroundColor);

        Integer backgroundAlpha = integer(data, "backgroundAlpha", "background_alpha");
        if (backgroundAlpha != null) widget.setBackgroundAlpha(backgroundAlpha);

        Integer hoveredBackgroundAlpha = integer(data, "hoveredBackgroundAlpha", "hovered_background_alpha");
        if (hoveredBackgroundAlpha != null) widget.setHoveredBackgroundAlpha(hoveredBackgroundAlpha);

        String alignmentStr = str(data, "alignment");
        if (alignmentStr != null) {
            WidgetDefinition.TextAlignment alignment = enumValue(WidgetDefinition.TextAlignment.class, alignmentStr);
            if (alignment != null) {
                widget.setAlignment(alignment);
            } else {
                plugin.getLogger().warning(where + ": invalid alignment '" + alignmentStr + "'");
            }
        }

        Object tooltip = get(data, "tooltip");
        if (tooltip != null) widget.setTooltip(toJava(tooltip));

        int[] tooltipColor = ints(data, 3, "tooltipColor", "tooltip_color");
        if (tooltipColor != null) widget.setTooltipColor(tooltipColor);

        Integer tooltipDelay = integer(data, "tooltipDelay", "tooltip_delay");
        if (tooltipDelay != null) widget.setTooltipDelay(tooltipDelay);

        Object onClick = get(data, "onClick", "on_click", "click");
        if (onClick != null) {
            WidgetDefinition.ClickAction action = parseClickAction(onClick, where, widget.getId());
            if (action != null) widget.setOnClick(action);
        }

        JTable hoverAnimation = table(data, "hoverAnimation", "hover_animation");
        if (hoverAnimation != null) {
            HoverAnimation animation = parseHoverAnimation(hoverAnimation, where);
            if (animation != null) widget.setHoverAnimation(animation);
        }

        return widget;
    }


    static void parseWidgetRotation(JTable data, WidgetDefinition widget) {
        float[] angles = floats(data, 3, "rotation", "rotate", "angle");
        if (angles != null) {
            widget.setRotation(angles[0], angles[1], angles[2]);
        } else {
            Double roll = number(data, "rotation", "rotate", "angle");
            if (roll != null) widget.setRotation(roll.floatValue());
        }
    }

    /**
     * Действие по клику. Формы записи:
     * <pre>
     * onClick: true                                          // функция скрипта с именем id виджета
     * onClick: "buySword"                                   // функция скрипта
     * onClick: "close"                                       // закрыть экран
     * onClick: { action: "RUN_SCRIPT", function: "buySword" }
     * onClick: { switchTo: "main_menu" }
     * onClick: { action: "SWITCH_SCREEN", target: "main_menu" }
     * onClick: { action: "CLOSE_SCREEN" }
     * onClick: { action: "NONE" }
     * </pre>
     */
    private WidgetDefinition.ClickAction parseClickAction(Object onClick, String where, String widgetId) {
        WidgetDefinition.ClickAction action = new WidgetDefinition.ClickAction();

        // onClick: true - вызвать функцию скрипта, названную как id виджета (без строки с именем);
        // onClick: false - ничего
        if (onClick instanceof Boolean b) {
            if (!b) { action.setAction(WidgetDefinition.ClickAction.ActionType.NONE); return action; }
            if (widgetId == null || widgetId.isBlank()) {
                plugin.getLogger().warning(where + ": onClick: true requires widget id (function name)");
                return null;
            }
            action.setAction(WidgetDefinition.ClickAction.ActionType.RUN_SCRIPT);
            action.setFunction(widgetId);
            return action;
        }

        if (onClick instanceof String s) {
            String value = s.trim();
            switch (value.toUpperCase(java.util.Locale.ROOT)) {
                case "", "NONE" -> action.setAction(WidgetDefinition.ClickAction.ActionType.NONE);
                case "CLOSE", "CLOSE_SCREEN" -> action.setAction(WidgetDefinition.ClickAction.ActionType.CLOSE_SCREEN);
                default -> {
                    action.setAction(WidgetDefinition.ClickAction.ActionType.RUN_SCRIPT);
                    action.setFunction(value);
                }
            }
            return action;
        }

        if (!(onClick instanceof JTable table)) {
            plugin.getLogger().warning(where + ": onClick must be true, a string or a table");
            return null;
        }

        String function = str(table, "function", "call");
        String target = str(table, "switchTo", "switch_to", "target", "screen");
        String actionStr = str(table, "action");

        WidgetDefinition.ClickAction.ActionType type;
        if (actionStr != null) {
            type = enumValue(WidgetDefinition.ClickAction.ActionType.class, actionStr);
            if (type == null) {
                plugin.getLogger().warning(where + ": invalid onClick action '" + actionStr + "'");
                return null;
            }
        } else if (function != null) {
            type = WidgetDefinition.ClickAction.ActionType.RUN_SCRIPT;
        } else if (target != null) {
            type = WidgetDefinition.ClickAction.ActionType.SWITCH_SCREEN;
        } else if (Boolean.TRUE.equals(bool(table, "close"))) {
            type = WidgetDefinition.ClickAction.ActionType.CLOSE_SCREEN;
        } else {
            type = WidgetDefinition.ClickAction.ActionType.NONE;
        }

        action.setAction(type);
        action.setFunction(function);
        action.setTarget(target);
        return action;
    }

    /**
     * Разбор hover-анимации
     */
    private HoverAnimation parseHoverAnimation(JTable data, String where) {
        HoverAnimation animation = new HoverAnimation();

        String typeStr = str(data, "type");
        if (typeStr != null) {
            HoverAnimation.AnimationType type = enumValue(HoverAnimation.AnimationType.class, typeStr);
            if (type == null) {
                plugin.getLogger().warning(where + ": invalid hover animation type '" + typeStr + "'");
                return null;
            }
            animation.setType(type);
        }

        Integer duration = integer(data, "duration");
        if (duration != null) animation.setDuration(duration);

        String easingStr = str(data, "easing");
        if (easingStr != null) {
            HoverAnimation.EasingType easing = enumValue(HoverAnimation.EasingType.class, easingStr);
            if (easing != null) {
                animation.setEasing(easing);
            } else {
                plugin.getLogger().warning(where + ": invalid easing '" + easingStr + "'");
            }
        }

        Boolean reverseOnExit = bool(data, "reverseOnExit", "reverse_on_exit");
        if (reverseOnExit != null) animation.setReverseOnExit(reverseOnExit);

        Integer delay = integer(data, "delay");
        if (delay != null) animation.setDelay(delay);

        Boolean loop = bool(data, "loop");
        if (loop != null) animation.setLoop(loop);

        Integer loopCount = integer(data, "loopCount", "loop_count");
        if (loopCount != null) animation.setLoopCount(loopCount);

        String presetStr = str(data, "preset");
        if (presetStr != null) {
            HoverAnimation.AnimationPreset preset = enumValue(HoverAnimation.AnimationPreset.class, presetStr);
            if (preset != null) {
                animation.setPreset(preset);
            } else {
                plugin.getLogger().warning(where + ": invalid animation preset '" + presetStr + "'");
            }
        }

        Double intensity = number(data, "intensity");
        if (intensity != null) animation.setIntensity(intensity.floatValue());

        float[] scale = floats(data, 3, "scale");
        if (scale != null) animation.setScale(scale);

        float[] offset = floats(data, 3, "offset");
        if (offset != null) animation.setOffset(offset);

        float[] rotation = floats(data, 3, "rotation");
        if (rotation != null) animation.setRotation(rotation);
        Double angle = number(data, "angle"); // скаляр: угол вокруг axis
        if (angle != null) animation.setRotation(new float[] {0.0f, angle.floatValue(), 0.0f});

        float[] axis = floats(data, 3, "axis");
        if (axis != null) animation.setAxis(axis);

        float[] translation = floats(data, 3, "translation");
        if (translation != null) animation.setTranslation(translation);

        List<?> effectsData = list(data, "effects");
        if (effectsData != null) {
            List<HoverAnimation> effects = new ArrayList<>(effectsData.size());
            for (Object item : effectsData) {
                if (item instanceof JTable effectTable) {
                    HoverAnimation effect = parseHoverAnimation(effectTable, where);
                    if (effect != null) effects.add(effect);
                }
            }
            animation.setEffects(effects.toArray(new HoverAnimation[0]));
        }

        return animation;
    }
}
