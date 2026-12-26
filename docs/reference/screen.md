# Экран (`screens/*.jmc`)

Файл экрана - конфиг Jumper: переменные верхнего уровня и есть конфиг. Можно использовать
выражения, переменные, тернарный оператор и `if`; циклов, функций и Java в конфиге нет.

```java
// screens/shop.jmc
String id = "shop";
String screenType = "PRIVATE";      // PRIVATE или PUBLIC
int tickRate = 4;                   // период обновления, тики (1-20)
double interactionRadius = 5;       // дальше - нет наведения и кликов (-1 = без ограничения)
double closeDistance = 10;          // дистанция автозакрытия (-1 = не закрывать)

dyn background = { color: [20, 20, 30], alpha: 200, scale: [12, 6, 1], anchor: "CENTER" };
// anchor - какая точка фона стоит в начале координат экрана (position [0,0,0] виджетов):
// "BOTTOM" (низ по центру, по умолчанию), "CENTER", "TOP_LEFT", … или доли [x, y] - [0.5, 0.5] = центр
String script = "shop.jmp";         // scripts/shop.jmp
dyn morph = { duration: 12, steps: 6 };   // анимация смены/закрытия экрана (см. ниже); по умолчанию выключена

dyn gold = "#FFD700";               // переменные можно переиспользовать
dyn widgets = [
    {
        id: "title",
        type: "TEXT_BUTTON",
        text: [ { text: "Магазин ", color: gold }, { text: "v2", color: "gray" } ],
        position: [0, 2, 0],
        scale: [0.6, 0.6, 0.6],
        backgroundAlpha: 0,
    },
    {
        id: "sword",
        type: "ITEM_BUTTON",
        material: "DIAMOND_SWORD",
        position: [-1.5, 0, 0],
        tooltip: "Алмазный меч - 100 монет",
        hoverAnimation: { type: "PRESET", preset: "LIFT" },
        onClick: "buySword",                        // void buySword(dyn widget, dyn player)
    },
    {
        id: "bricks",
        type: "SPRITE_BUTTON",                      // любой спрайт клиента (1.21.9+), плоский как текст
        sprite: "block/bricks",                     // atlas по умолчанию: items для item/..., иначе blocks
        hoveredSprite: "block/cracked_stone_bricks",
        position: [1.5, 0, 0],
        scale: [2, 2, 1],                           // спрайт = 8×8 текстовых пикселей = 0.2 блока при scale 1
        backgroundAlpha: 0,
    },
    {
        id: "quest",
        type: "TEXT_BUTTON",                        // спрайты можно вставлять и в текст
        text: [ { text: "Принести: ", color: "gray" }, { sprite: "item/iron_ingot" }, { text: " x3", color: "white" } ],
        position: [0, -1, 0],
    },
    { id: "back",  type: "TEXT_BUTTON", text: "Назад",   position: [-3, -2, 0], onClick: { switchTo: "demo_menu" } },
    { id: "close", type: "TEXT_BUTTON", text: "Закрыть", position: [3, -2, 0],  onClick: "close" },
];
```

Поля виджетов: `id`, `type`, `position`, `scale`, `tolerance`, `translation`, `rotation`, `text`, `hoveredText`,
`alignment`, `backgroundColor`, `backgroundAlpha`, `hoveredBackgroundColor`, `hoveredBackgroundAlpha`,
`material`, `meta`, `glowOnHover`, `glowColor`, `sprite`, `atlas`, `hoveredSprite`, `spriteColor`, `hoveredSpriteColor`,
`lineWidth` (ширина переноса текста, px шрифта; 200 по умолчанию), `shadow` (тень текста, `true`/`false`, у текста и спрайтов), `tooltip`, `tooltipColor`, `tooltipDelay`, `clickSound`, `hoverSound`, `onClick`, `hoverAnimation`. Тип можно не писать: есть `material` - `ITEM_BUTTON`, есть `sprite` - `SPRITE_BUTTON`,
иначе `TEXT_BUTTON`. `SPRITE_BUTTON` - это TextDisplay с компонентом-объектом (`{"atlas": ..., "sprite": ...}`),
поэтому у него есть фон, hover и `tolerance` как у текстовой кнопки; из скрипта - `widget.sprite("item/apple")`.
Атласы клиента: `minecraft:items`, `minecraft:blocks`, `minecraft:gui` для иконок эффектов (`mob_effect/speed`), `minecraft:gui`
(`hud/heart/full`), `minecraft:particles` (`heart`), `minecraft:paintings`, `minecraft:banner_patterns`,
`minecraft:shield_patterns`, `minecraft:armor_trims`. Имя спрайта - путь к png внутри папки атласа без расширения.
Голое имя без атласа плагин дополняет сам: `mace` → `item/mace` (items), `bricks` → `block/bricks` (blocks),
`speed` → `mob_effect/speed` в gui. Сегменты без `color` всегда белые - цвет соседнего сегмента не протекает.
Имена из прежних YAML-файлов в snake_case (`tick_rate`, `screen_type`) тоже принимаются.

## Компоненты предмета

Для `ITEM_BUTTON` доступны компоненты, которые принимает `/give` на сервере. Плагин разбирает их при загрузке экрана.
В таблице `meta` можно опускать префикс `minecraft:`. Ключи с двоеточием заключайте в кавычки.
В [веб-конструкторе](../guide/editor.md#метаданные-предметов) поле **Метаданные** принимает значение `meta` без имени поля.

| Компонент | Пример значения | Что меняется |
| --- | --- | --- |
| `custom_model_data` | `{ floats: [1001] }` | Ресурспак выбирает модель по числу. В тестовом паке это огненный незеритовый топор. |
| `item_model` | `"nexo:northern_axe"` | Выбирает модель по идентификатору. |
| `enchantments` | `{ lure: 3 }` | Добавляет зачарование «Приманка III». |
| `enchantment_glint_override` | `true` или `false` | Включает или скрывает блеск без изменения зачарований. Для режима «Авто» удалите компонент. |
| `custom_data` | `{ "shop:id": "Axe_01" }` | Хранит произвольные данные с сохранением регистра ключей и строк. |
| `unbreakable` | `{}` | Устанавливает компонент без параметров. |

Пример предмета с моделью и данными Nexo

```js
{
    id: "axe",
    material: "minecraft:netherite_axe",
    meta: {
        unbreakable: {},
        "minecraft:item_model": "nexo:northern_axe",
        enchantments: { efficiency: 5 },
        custom_data: { PublicBukkitValues: { "nexo:id": "northern_axe" } }
    }
}
```

Для отображения модели нужен соответствующий ресурс-пак. Поле `nexo:id` записывает данные предмета.
DisplayLib не вызывает генератор предметов Nexo. Остальные компоненты задайте явно, если они нужны.

Для точных типов SNBT, массивов и удаления компонентов через `!` используйте строку.
Обе записи ниже равнозначны. Указывайте только аргумент предмета, без команды, игрока и количества.

```js
{ material: "DIAMOND_AXE", meta: "[unbreakable={},custom_data={'custom:custom':{flag:1b,scale:5.0f}}]" }
{ material: "diamond_axe[unbreakable={},custom_data={'custom:custom':{flag:1b,scale:5.0f}}]" }
```

Ключи верхнего уровня должны быть зарегистрированы на сервере. Произвольные данные храните в `custom_data`.
Если парсер отверг компоненты, в журнале появится предупреждение с именем файла и виджета, а на экране останется базовый предмет.
В таблице `meta.enchantments` неверные записи пропускаются отдельно. Допустимые уровни от 1 до 255.
Пример `{ material: "DIAMOND", meta: { enchantments: { lure: 3 } } }` показывает алмаз с «Приманкой III».

Примеры экранов можно открыть командами `/displaylib open demo_item_meta` и `/displaylib open demo_item_components`.

## Головы игроков

```java
{ id: "hello", text: [ { text: "Привет от " }, { player: "Steve" }, { text: "!" } ] },   // голова в тексте, 8×8 как спрайт
{ id: "avatar", player: "Notch", hoveredPlayer: "jeb_", hat: false, scale: [3, 3, 1] },  // SPRITE_BUTTON с головой вместо спрайта
```

Объект `player` текстового компонента (клиент 1.21.9+, то же, что `{"type":"object","object":"player","player":"Steve"}` в tellraw):
квадрат 8×8 текстовых пикселей, текстуру клиент берёт сам по нику - профиль или текстуру с сервера передать нельзя,
поэтому задаётся только ник. `hat` - слой шапки скина (по умолчанию да), `color` - тинт как у спрайтов.
Из скрипта: `widget.player("Steve")`, `widget.player("Steve", false)`.

## Поворот, тинт спрайтов, звуки

```java
{ id: "tag", text: "NEW", rotation: 15 },                                   // градусы в плоскости экрана, + = против часовой
{ id: "tilted", text: "NEW", rotation: [20, 35, 10] },                      // углы X, Y, Z в градусах
{ id: "hp", atlas: "minecraft:gui", sprite: "hud/heart/container", spriteColor: "red", hoveredSpriteColor: "#ff9999" },
{ id: "quest", text: [ { text: "HP " }, { atlas: "minecraft:gui", sprite: "hud/heart/full", color: "red" } ] },
{ id: "buy", text: "Купить", clickSound: { sound: "block.note_block.pling", volume: 0.6, pitch: 1.4 }, hoverSound: "ui.button.click", onClick: true },
{ id: "silent", text: "Тихо", clickSound: false },
```

- `rotation` вращает виджет и его зону наведения вокруг центра. Массив `[x, y, z]` задаёт углы в градусах.
  Вращения применяются в порядке X → Y → Z. X направлена вправо, Y вверх, Z к зрителю.
  Число задаёт только угол Z, положительный угол вращает против часовой стрелки.
- У фона `background.rotation: [x, y, z]` задаёт поворот вокруг его центра.
- В `hoverAnimation` те же три угла поддерживают `ROTATE`, `TRANSFORM` и пресеты `WOBBLE` и `SPIN`.
  Поворот применяется относительно базовой ориентации. Например, `hoverAnimation: { type: "ROTATE", rotation: [20, 35, 10] }`.
  Старая запись с `axis: [x, y, z]` продолжает применять `angle` или средний элемент `rotation` как угол вокруг этой оси.
- Тинт спрайта - это цвет текста компонента: клиент умножает текстуру на цвет. Белые и серые иконки (HUD, эффекты,
  узоры) красятся чисто, цветные предметы лишь затемняются. `hoveredSpriteColor` считается hover-реакцией.
- Звуки: ключ клиента (`ui.button.click`), константа (`UI_BUTTON_CLICK`), таблица `{ sound, volume, pitch }` или `false`.
  По умолчанию клик у текста/спрайта - `block.dispenser.fail` (pitch 2), у предмета - `ui.button.click`; `hoverSound` по
  умолчанию нет (и он тоже делает виджет интерактивным).

## Действия `onClick`

| Запись | Что делает |
|---|---|
| `onClick: true` | вызвать функцию скрипта, названную как `id` виджета: `void <id>(widget, player)` |
| `onClick: "buySword"` | вызвать функцию `buySword(widget, player)` скрипта |
| `onClick: { switchTo: "demo_menu" }` | открыть другой экран на том же месте |
| `onClick: "close"` | закрыть экран |
| `onClick: { action: "RUN_SCRIPT", function: "f" }` | полная форма (`NONE`, `SWITCH_SCREEN` + `target`, `CLOSE_SCREEN`, `RUN_SCRIPT` + `function`) |

## Кадровая анимация текста

```java
{ id: "loading", frames: ["Загрузка", "Загрузка.", "Загрузка.."], frameInterval: 6 },
{ id: "play", text: "Играть", hoveredFrames: ["> Играть", " > Играть"], hoveredFrameInterval: 3, onClick: true },
```

`frames` - кадры (строки или массивы сегментов, как `text`), сменяются каждые `frameInterval` тиков;
`hoveredFrames` - свой набор при наведении (`hoveredFrameInterval`, по умолчанию как `frameInterval`;
на публичном экране - у каждого наведённого игрока свои, при `screens.packets`). `text` при этом - первый кадр. Из скрипта: `widget.frames(list, ticks)`,
`widget.hoveredFrames(list, ticks)`; `widget.text(...)` отменяет анимацию. Кадры тикаются каждый серверный тик
независимо от `tickRate` (одна общая задача; у экрана без кадров это проверка пустого списка).
Пример: `demo_frames`.

## Статические виджеты (не тикаются)

При каждой загрузке экранов (старт, `/displaylib reload`, hot reload) плагин разбирает их и составляет
для каждого экрана список виджетов, за взглядом на которые следить незачем. Виджет не тикается, если
**все** три условия выполнены:

1. клик ничего не делает: `onClick` нет / `none`; функция скрипта не объявлена или пустая (`void b(dyn w, dyn p) {}`);
   `switchTo` на несуществующий или публичный экран; на публичном экране - любые `switchTo`/`close`;
2. нет реакции на наведение: подсказки, hover-анимации, hover-звука, другого текста/спрайта/тинта, свечения предмета;
3. фон при наведении не отличается: RGBA совпадают, либо альфа обоих фонов 0 (фона не видно - RGB не важен).

Отдельно: виджет с `tolerance` `<= 0` по любой оси не тикается всегда - в зону нулевого размера не попасть взглядом.

Такие виджеты не попадают в список обсчитываемых на тике и не перехватывают клики; экран из одних
надписей не делает hit-test вовсе. `/displaylib list` показывает число виджетов и не тикаемые id.
Скрипт для п. 1 только разбирается (без выполнения); функции из `import` считаются рабочими.
`/displaylib validate` перечитывает экраны и показывает в чате всё, что в игре проявится как «кнопка не работает»:
дубли `id`, клики в никуда, отсутствующие скрипты и функции. Редактор показывает те же предупреждения в панели экрана.

## Как экраны показываются: пакеты

По умолчанию (`dyn screens = { packets: true, viewDistance: 64 };` в `config.jmc`) сущностей экранов нет в мире:
сервер держит их вне мира и отправляет игрокам пакетами в конце каждого тика. Что это даёт:

- **Приватный экран видит только владелец.** Другие игроки его не видят и не мешают ему.
- **Наведение на публичном экране - у каждого своё.** Игрок, смотрящий на кнопку, видит её hover-фон,
  `hoveredText`/`hoveredFrames`, `hoverAnimation`, свечение предмета и слышит `hoverSound`; остальные видят
  кнопку как была. Пока игрок наведён, изменения из скрипта (`widget.text(...)`, кадры) доходят и до него, кроме
  полей, которые меняет само наведение (например, фон) - они вернутся к общим значениям, когда взгляд уйдёт и
  обратная анимация доиграет.
- Публичный экран видят игроки ближе `screens.viewDistance` блоков (по умолчанию 64); взаимодействовать -
  в пределах `interactionRadius` экрана, как раньше.
- Сущности не сохраняются в чанк и не попадают в трекер сервера: после падения сервера в мире не остаётся
  «осиротевших» display, выгрузка чанка экран не трогает.

`packets: false` - обычные сущности мира, как в прежних версиях: их видят все, а на публичных экранах работают
только подсказки (hover-анимации у общей сущности были бы видны всем сразу). На сервере другой версии плагин сам
вернётся к сущностям (в консоли: `Screens: shown as entities`).

## Morph - анимация смены и закрытия экрана

```java
dyn morph = { enabled: true, duration: 12, steps: 6 };   // или boolean morph = true; или int morph = 12;
```

При `switchTo` между экранами (и при закрытии) экран не исчезает мгновенно:

- виджет с тем же `id` и тем же типом сущности (текст/спрайт ↔ текст/спрайт, предмет ↔ предмет)
  на обоих экранах **переезжает**: позицию, масштаб и цвет фона интерполирует клиент за `duration`
  тиков (1-59); содержимое и цвет текста клиент не интерполирует - они меняются по `steps` шагам:
  общие начало и конец строки остаются, середина старого текста «съедается», середина нового
  «вырастает» (`"text"` → `"extext"`, `"exatext"`, … `"example text"`), цвет идёт от старого к новому
  по RGB; предмет `ITEM_BUTTON` сменяется на половине пути;
- виджет только старого экрана сжимается в ноль, его фон становится прозрачным, потом удаляется;
- виджет только нового экрана вырастает из нуля с прозрачного фона;
- фон экрана - такой же «переезжающий» виджет (размер, позиция, цвет).

При переключении действует `morph` открываемого экрана, при закрытии - закрываемого.
Пока переход идёт, наведение и клики не обрабатываются. `steps` по умолчанию - `duration / 2`.

**Цель анимации - состояние виджетов после `onOpen`.** Порядок при переключении: `onClose("switch")` старого
экрана → создание нового → его `onOpen` → старт morph. Всё, что скрипт выставил в `onOpen` (`widget.text`,
`bgColor`, `scale`, `rotation`, …), и есть конечное состояние: строки перетекают из старого текста в новый,
фон кнопок - к цвету из `onOpen`, а значения из файла служат лишь заглушками. Изменения, сделанные скриптом
во время перехода (таймеры), не дёргают сущности, а применяются по его окончании.

**`switchTo` на тот же `id`** (`screen.switchTo(screen.id())`) тоже идёт через morph: экран открывается заново,
одноимённые виджеты переезжают сами в себя - так делается постраничный список, где каждая страница
анимированно сменяет предыдущую. Состояние между такими переключениями переносите через `storage`:
`screen.data` и переменные скрипта живут, пока открыт экземпляр экрана, и при переоткрытии начинаются заново.

```java
// onOpen читает страницу из storage и пишет слова в строки; ▶ - следующая страница тем же экраном
void onOpen() {
    int page = storage.get("page", 0);
    for (int i = 0; i < 8; i++) screen.widget("row_" + (i + 1)).text(words[page * 8 + i]);
}
void next(dyn widget, dyn player) {
    storage.set("page", storage.get("page", 0) + 1);
    screen.switchTo(screen.id());
}
```

Прозрачность текста не анимируется: клиент интерполирует `text_opacity` как знаковый байт.
Пример: `morph_menu` → `morph_shop` → `morph_settings` (`/displaylib open morph_menu`); все `demo_*` экраны тоже переходят друг в друга через morph;
постраничный список с morph на тот же экран - `demo_pages` (`/displaylib open demo_pages`).

## Система координат

Позиция виджета задаётся относительно центра фона в локальных осях экрана:

```
        Y+
        |
 -X ----+---- +X    (смотришь на экран)
        |
        Y-
```
