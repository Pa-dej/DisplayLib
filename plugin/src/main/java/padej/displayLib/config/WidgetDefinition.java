package padej.displayLib.config;

import org.bukkit.inventory.ItemStack;
import padej.displayLib.ui.WidgetRotation;

import java.util.Map;

/**
 * Определение виджета из файла экрана ({@code .jmc}).
 * 
 * <p>Виджет - это интерактивный элемент экрана, который может отображать текст,
 * предметы и реагировать на клики игрока.</p>
 * 
 * <h2>Типы виджетов:</h2>
 * <ul>
 * <li><b>TEXT_BUTTON</b> - Текстовая кнопка с поддержкой форматирования</li>
 * <li><b>ITEM_BUTTON</b> - Кнопка с отображением предмета Minecraft</li>
 * </ul>
 * 
 * <h2>Пример TEXT_BUTTON:</h2>
 * <pre>{@code
 * {
 *     id: "my_button",                       // Уникальный ID виджета
 *     type: "TEXT_BUTTON",                   // Тип виджета
 *     text: "Нажми меня",                    // Простой текст
 *     hoveredText: "Кликни!",                // Текст при наведении
 *     position: [0, 0.5, 0],                 // Позиция [x, y, z]
 *     scale: [0.2, 0.2, 0.2],                // Размер [x, y, z]
 *     tolerance: [0.08, 0.08],               // Зона наведения [полуширина, полувысота]
 *     backgroundColor: [50, 50, 50],         // RGB цвет фона
 *     backgroundAlpha: 180,                  // Прозрачность фона
 *     hoveredBackgroundColor: [80, 80, 80],  // RGB цвет при наведении
 *     hoveredBackgroundAlpha: 200,           // Прозрачность при наведении
 *     alignment: "CENTERED",                 // LEFT, CENTERED, RIGHT
 *     tooltip: "Подсказка",
 *     tooltipDelay: 10,                      // Задержка показа в тиках
 *     onClick: "onButtonClick",              // Функция скрипта: void onButtonClick(dyn widget, dyn player)
 * }
 * }</pre>
 * 
 * <h2>Пример ITEM_BUTTON:</h2>
 * <pre>{@code
 * {
 *     id: "sword_button",
 *     type: "ITEM_BUTTON",
 *     material: "DIAMOND_SWORD",             // Материал предмета
 *     position: [1, 0, 0],
 *     scale: [0.3, 0.3, 0.3],
 *     glowOnHover: true,                     // Свечение при наведении
 *     glowColor: [0, 255, 255],              // RGB цвет свечения
 *     tooltip: "Алмазный меч",
 *     onClick: { switchTo: "weapon_menu" },  // Переключение на другой экран
 * }
 * }</pre>
 * 
 * <h2>Форматированный текст и tooltip:</h2>
 * <p>Поля text, hoveredText, formattedText, formattedHoveredText и tooltip принимают
 * либо строку, либо массив сегментов:</p>
 * <pre>{@code
 * text: [ { text: "Красный ", color: "#FF0000" }, { text: "синий", color: "blue" } ],
 * tooltip: [ { text: "Урон: ", color: "gray" }, { text: "25", color: "red" } ],
 * }</pre>
 * <p>Цвет - hex ("#FF0000") или имя ("red", "gold", "gray", ...). Так как файл экрана -
 * конфиг Jumper, повторяющиеся значения можно вынести в переменные:
 * {@code dyn gold = "#FFD700";} и затем {@code color: gold}.</p>
 * 
 * @see ScreenDefinition
 */
public class WidgetDefinition {
    /** Уникальный идентификатор виджета для доступа из скрипта */
    private String id;
    
    /** Тип виджета (TEXT_BUTTON, ITEM_BUTTON или SPRITE_BUTTON) */
    private WidgetType type;
    
    /** Позиция виджета [x, y, z] относительно центра экрана */
    private float[] position = {0.0f, 0.0f, 0.0f};
    
    /** Размер виджета [scaleX, scaleY, scaleZ] */
    private float[] scale = {0.15f, 0.15f, 0.15f};
    
    /** Область клика [горизонтальная, вертикальная] в блоках */
    private float[] tolerance = {0.06f, 0.06f};
    
    /** Точная настройка позиции [x, y, z] для устранения артефактов */
    private float[] translation = {0.0f, 0.0f, 0.0f};
    private WidgetRotation rotation = WidgetRotation.ZERO;
    /** Ширина переноса TextDisplay, px шрифта (клиент: 200). */
    private int lineWidth = 200;
    
    // ===== Поля для TEXT_BUTTON =====
    
    /** 
     * Основной текст виджета (для TEXT_BUTTON).
     * 
     * <p>Поддерживает два формата:</p>
     * <ul>
     * <li><b>Простая строка:</b> "Простой текст"</li>
     * <li><b>Массив объектов:</b> [{text: "Красный ", color: "#FF0000"}, {text: "синий", color: "blue"}]</li>
     * </ul>
     */
    private String text;
    
    /** 
     * Текст при наведении курсора (для TEXT_BUTTON).
     * 
     * <p>Поддерживает два формата:</p>
     * <ul>
     * <li><b>Простая строка:</b> "Текст при наведении"</li>
     * <li><b>Массив объектов:</b> [{text: "Наведен!", color: "yellow"}]</li>
     * </ul>
     */
    private String hoveredText;
    
    /** 
     * Форматированный текст с поддержкой цветов (для TEXT_BUTTON).
     * 
     * <p>Поддерживает два формата:</p>
     * <ul>
     * <li><b>Простая строка:</b> "Простой текст"</li>
     * <li><b>Массив объектов:</b> [{text: "Красный ", color: "#FF0000"}, {text: "синий", color: "blue"}]</li>
     * </ul>
     * 
     * <p>Если указан formattedText, он используется вместо поля text.</p>
     */
    private Object formattedText;
    
    /** 
     * Форматированный текст при наведении (для TEXT_BUTTON).
     * 
     * <p>Поддерживает два формата:</p>
     * <ul>
     * <li><b>Простая строка:</b> "Текст при наведении"</li>
     * <li><b>Массив объектов:</b> [{text: "Наведен!", color: "yellow"}]</li>
     * </ul>
     * 
     * <p>Если указан formattedHoveredText, он используется вместо поля hoveredText.</p>
     */
    private Object formattedHoveredText;

    /**
     * Кадры текстовой анимации: строки или массивы сегментов, сменяют друг друга каждые
     * {@link #frameInterval} тиков. Если заданы, {@code text} = первый кадр.
     */
    private java.util.List<Object> frames;
    private int frameInterval = 10;
    /** Кадры при наведении (приватные экраны); интервал -1 = как у {@link #frameInterval}. */
    private java.util.List<Object> hoveredFrames;
    private int hoveredFrameInterval = -1;
    
    /** Выравнивание текста (LEFT, CENTERED, RIGHT) */
    private TextAlignment alignment = TextAlignment.CENTERED;
    
    /** RGB цвет фона [красный, зеленый, синий] (0-255) */
    private int[] backgroundColor = {0, 0, 0};
    
    /** Прозрачность фона (0-255, где 0 = прозрачный, 255 = непрозрачный) */
    private int backgroundAlpha = 0;
    
    /** RGB цвет фона при наведении [красный, зеленый, синий] (0-255) */
    private int[] hoveredBackgroundColor = {60, 60, 60};
    
    /** Прозрачность фона при наведении (0-255) */
    private int hoveredBackgroundAlpha = 0;
    
    // ===== Поля для SPRITE_BUTTON =====

    /**
     * Спрайт из атласа клиента (для SPRITE_BUTTON), например {@code "item/diamond_sword"} или
     * {@code "block/bricks"}. Рисуется текстовым компонентом-объектом (1.21.9+): квадрат 8×8 текстовых
     * пикселей, масштабируется через {@code scale}.
     */
    private String sprite;

    /**
     * Атлас спрайта (для SPRITE_BUTTON): {@code "minecraft:items"} или {@code "minecraft:blocks"}.
     * Если не задан - {@code items} для спрайтов {@code item/...}, иначе {@code blocks} (как у клиента).
     */
    private String atlas;

    /** Спрайт при наведении (для SPRITE_BUTTON); если не задан - тот же, что {@link #sprite}. */
    private String hoveredSprite;
    /** Голова игрока вместо спрайта (объект player, клиент 1.21.9+): ник; текстуру клиент берёт сам. */
    private String player;
    private String hoveredPlayer;
    /** Слой шапки скина у головы. */
    private boolean hat = true;
    /** Тинт спрайта (имя или hex, как color у текста); null - без тинта. */
    private String spriteColor;
    /** Тинт при наведении; null - как spriteColor. */
    private String hoveredSpriteColor;

    // ===== Поля для ITEM_BUTTON =====
    
    /** Материал предмета для отображения (для ITEM_BUTTON) */
    private String material;
    private ItemStack itemStack;
    
    /** Включить свечение при наведении (для ITEM_BUTTON) */
    private boolean glowOnHover = true;
    /** Тень текста (TextDisplay.shadowed), TEXT_BUTTON / SPRITE_BUTTON */
    private boolean shadow = false;

    /**
     * Статический виджет (результат {@link ScreenAnalyzer} при загрузке): клик ничего не делает и
     * реакции на наведение нет - на тиках экрана не проверяется. Не читается из файла.
     */
    private boolean inert = false;
    
    /** RGB цвет свечения [красный, зеленый, синий] (0-255) */
    private int[] glowColor;
    
    // ===== Общие свойства =====
    
    /** 
     * Текст подсказки, отображаемой при наведении.
     * 
     * <p>Поддерживает два формата:</p>
     * <ul>
     * <li><b>Простая строка:</b> "Простая подсказка"</li>
     * <li><b>Массив объектов:</b> [{text: "Урон: ", color: "gray"}, {text: "25", color: "red"}]</li>
     * </ul>
     * 
     * <p>Поддерживаемые поля в объектах:</p>
     * <ul>
     * <li><b>text</b> - текст компонента (обязательное)</li>
     * <li><b>color</b> - цвет текста (hex "#FF0000" или именованный "red", "blue" и т.д.)</li>
     * </ul>
     */
    private Object tooltip;
    
    /** RGB цвет текста подсказки [красный, зеленый, синий] (0-255) */
    private int[] tooltipColor = {134, 135, 136};
    
    /** Задержка показа подсказки в тиках (20 тиков = 1 секунда) */
    private int tooltipDelay = 0;
    
    /** Действие при клике на виджет */
    private ClickAction onClick;
    
    /** Анимация при наведении курсора */
    private HoverAnimation hoverAnimation;
    /** Звук клика; null - дефолт виджета (текст: block.dispenser.fail, предмет: ui.button.click). */
    private SoundSpec clickSound;
    /** Звук при наведении; null - нет. */
    private SoundSpec hoverSound;
    
    public WidgetDefinition() {}
    
    // Getters and setters
    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    
    public WidgetType getType() { return type; }
    public void setType(WidgetType type) { this.type = type; }
    
    public float[] getPosition() { return position; }
    public void setPosition(float[] position) { this.position = position; }
    
    public float[] getScale() { return scale; }
    public void setScale(float[] scale) { this.scale = scale; }
    
    public float[] getTolerance() { return tolerance; }
    public void setTolerance(float[] tolerance) { this.tolerance = tolerance; }
    
    public float[] getTranslation() { return translation; }
    public float getRotation() { return rotation.z(); }
    public WidgetRotation getRotationXYZ() { return rotation; }
    public int getLineWidth() { return lineWidth; }
    public void setLineWidth(int w) { this.lineWidth = w; }
    public void setRotation(float rotation) { this.rotation = this.rotation.withZ(rotation); }
    public void setRotation(float x, float y, float z) { this.rotation = new WidgetRotation(x, y, z); }
    public void setTranslation(float[] translation) { this.translation = translation; }
    
    public String getText() { return text; }
    public void setText(String text) { this.text = text; }
    
    public String getHoveredText() { return hoveredText; }
    public void setHoveredText(String hoveredText) { this.hoveredText = hoveredText; }
    
    public Object getFormattedText() { return formattedText; }
    public void setFormattedText(Object formattedText) { this.formattedText = formattedText; }
    
    public Object getFormattedHoveredText() { return formattedHoveredText; }
    public void setFormattedHoveredText(Object formattedHoveredText) { this.formattedHoveredText = formattedHoveredText; }
    
    public java.util.List<Object> getFrames() { return frames; }
    public void setFrames(java.util.List<Object> frames) { this.frames = frames != null && !frames.isEmpty() ? frames : null; }
    public int getFrameInterval() { return frameInterval; }
    public void setFrameInterval(int ticks) { this.frameInterval = Math.max(1, ticks); }
    public java.util.List<Object> getHoveredFrames() { return hoveredFrames; }
    public void setHoveredFrames(java.util.List<Object> frames) { this.hoveredFrames = frames != null && !frames.isEmpty() ? frames : null; }
    /** Интервал кадров при наведении; если не задан - как у обычных кадров. */
    public int getHoveredFrameInterval() { return hoveredFrameInterval > 0 ? hoveredFrameInterval : frameInterval; }
    public void setHoveredFrameInterval(int ticks) { this.hoveredFrameInterval = ticks; }

    public TextAlignment getAlignment() { return alignment; }
    public void setAlignment(TextAlignment alignment) { this.alignment = alignment; }
    
    public int[] getBackgroundColor() { return backgroundColor; }
    public void setBackgroundColor(int[] backgroundColor) { this.backgroundColor = backgroundColor; }
    
    public int getBackgroundAlpha() { return backgroundAlpha; }
    public void setBackgroundAlpha(int backgroundAlpha) { this.backgroundAlpha = backgroundAlpha; }
    
    public int[] getHoveredBackgroundColor() { return hoveredBackgroundColor; }
    public void setHoveredBackgroundColor(int[] hoveredBackgroundColor) { this.hoveredBackgroundColor = hoveredBackgroundColor; }
    
    public int getHoveredBackgroundAlpha() { return hoveredBackgroundAlpha; }
    public void setHoveredBackgroundAlpha(int hoveredBackgroundAlpha) { this.hoveredBackgroundAlpha = hoveredBackgroundAlpha; }
    
    public String getMaterial() { return material; }
    public String getSprite() { return sprite; }
    public String getPlayer() { return player; }
    public void setPlayer(String p) { this.player = p; }
    public String getHoveredPlayer() { return hoveredPlayer; }
    public void setHoveredPlayer(String p) { this.hoveredPlayer = p; }
    public boolean isHat() { return hat; }
    public void setHat(boolean h) { this.hat = h; }
    public void setSprite(String sprite) { this.sprite = sprite; }
    public String getAtlas() { return atlas; }
    public void setAtlas(String atlas) { this.atlas = atlas; }
    public String getHoveredSprite() { return hoveredSprite; }
    public void setHoveredSprite(String hoveredSprite) { this.hoveredSprite = hoveredSprite; }
    public String getSpriteColor() { return spriteColor; }
    public void setSpriteColor(String c) { this.spriteColor = c; }
    public String getHoveredSpriteColor() { return hoveredSpriteColor; }
    public void setHoveredSpriteColor(String c) { this.hoveredSpriteColor = c; }
    public void setMaterial(String material) { this.material = material; this.itemStack = null; }
    public ItemStack getItemStack() { return itemStack == null ? null : itemStack.clone(); }
    void setItemStack(ItemStack itemStack) { this.itemStack = itemStack; }
    
    public boolean isGlowOnHover() { return glowOnHover; }

    public boolean isInert() { return inert; }
    public void setInert(boolean inert) { this.inert = inert; }
    public void setGlowOnHover(boolean glowOnHover) { this.glowOnHover = glowOnHover; }
    public boolean isShadow() { return shadow; }
    public void setShadow(boolean shadow) { this.shadow = shadow; }
    
    public int[] getGlowColor() { return glowColor; }
    public void setGlowColor(int[] glowColor) { this.glowColor = glowColor; }
    
    public Object getTooltip() { return tooltip; }
    public void setTooltip(Object tooltip) { this.tooltip = tooltip; }
    
    public int[] getTooltipColor() { return tooltipColor; }
    public void setTooltipColor(int[] tooltipColor) { this.tooltipColor = tooltipColor; }
    
    public int getTooltipDelay() { return tooltipDelay; }
    public void setTooltipDelay(int tooltipDelay) { this.tooltipDelay = tooltipDelay; }
    
    public ClickAction getOnClick() { return onClick; }
    public void setOnClick(ClickAction onClick) { this.onClick = onClick; }
    
    public SoundSpec getClickSound() { return clickSound; }
    public void setClickSound(SoundSpec s) { this.clickSound = s; }
    public SoundSpec getHoverSound() { return hoverSound; }
    public void setHoverSound(SoundSpec s) { this.hoverSound = s; }
    public HoverAnimation getHoverAnimation() { return hoverAnimation; }
    public void setHoverAnimation(HoverAnimation hoverAnimation) { this.hoverAnimation = hoverAnimation; }
    
    /**
     * Типы виджетов определяют способ отображения и взаимодействия.
     * 
     * <ul>
     * <li><b>TEXT_BUTTON</b> - Текстовая кнопка с поддержкой форматирования,
     *     цветов, стилей и настраиваемого фона.</li>
     * <li><b>ITEM_BUTTON</b> - Кнопка с отображением предмета Minecraft,
     *     поддерживает свечение и различные материалы.</li>
     * <li><b>SPRITE_BUTTON</b> - Плоский спрайт из атласа клиента (любая текстура предмета или блока),
     *     рисуется как TextDisplay, поэтому поддерживает фон и hover как текстовая кнопка.</li>
     * </ul>
     */
    public enum WidgetType {
        /** Текстовая кнопка с форматированием */
        TEXT_BUTTON,
        /** Кнопка с предметом */
        ITEM_BUTTON,
        /** Кнопка-спрайт из атласа клиента (текстовый компонент-объект, 1.21.9+) */
        SPRITE_BUTTON
    }
    
    /**
     * Выравнивание текста в TEXT_BUTTON виджетах.
     * 
     * <ul>
     * <li><b>LEFT</b> - Выравнивание по левому краю</li>
     * <li><b>CENTERED</b> - Выравнивание по центру (по умолчанию)</li>
     * <li><b>RIGHT</b> - Выравнивание по правому краю</li>
     * </ul>
     */
    public enum TextAlignment {
        /** Выравнивание по левому краю */
        LEFT,
        /** Выравнивание по центру */
        CENTERED, 
        /** Выравнивание по правому краю */
        RIGHT
    }
    
    /**
     * Действие при клике на виджет.
     * 
     * <p>Определяет что происходит когда игрок кликает на виджет.</p>
     * 
     * <p><b>Типы действий:</b></p>
     * <ul>
     * <li><b>NONE</b> - Никакого действия</li>
     * <li><b>SWITCH_SCREEN</b> - Переключение на другой экран</li>
     * <li><b>RUN_SCRIPT</b> - Вызов функции скрипта</li>
     * <li><b>CLOSE_SCREEN</b> - Закрытие текущего экрана</li>
     * </ul>
     * 
     * <p><b>Примеры (.jmc):</b></p>
     * <pre>{@code
     * onClick: "handleButtonClick"                        // функция скрипта
     * onClick: { action: "RUN_SCRIPT", function: "handleButtonClick" }
     * onClick: { switchTo: "main_menu" }                  // переключение экрана
     * onClick: { action: "SWITCH_SCREEN", target: "main_menu" }
     * onClick: "close"                                    // закрытие экрана
     * onClick: { action: "CLOSE_SCREEN" }
     * }</pre>
     */
    public static class ClickAction {
        /** Тип действия при клике */
        private ActionType action;
        
        /** Целевой экран для SWITCH_SCREEN */
        private String target;
        
        /** Путь к скрипту для RUN_SCRIPT (устаревшее, используйте function) */
        private String script;
        
        /** Имя функции скрипта для RUN_SCRIPT */
        private String function;
        
        /** Дополнительные параметры (зарезервировано для будущего использования) */
        private Map<String, Object> parameters;
        
        public ClickAction() {}
        
        // Getters and setters
        public ActionType getAction() { return action; }
        public void setAction(ActionType action) { this.action = action; }
        
        public String getTarget() { return target; }
        public void setTarget(String target) { this.target = target; }
        
        public String getScript() { return script; }
        public void setScript(String script) { this.script = script; }
        
        public String getFunction() { return function; }
        public void setFunction(String function) { this.function = function; }
        
        public Map<String, Object> getParameters() { return parameters; }
        public void setParameters(Map<String, Object> parameters) { this.parameters = parameters; }
        
        /**
         * Типы действий при клике на виджет.
         */
        public enum ActionType {
            /** Никакого действия */
            NONE,
            /** Переключиться на другой экран */
            SWITCH_SCREEN,
            /** Вызвать функцию скрипта */
            RUN_SCRIPT,
            /** Закрыть текущий экран */
            CLOSE_SCREEN
        }
    }
}
