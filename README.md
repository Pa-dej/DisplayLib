# DisplayLib

[![plugin](https://github.com/Pa-dej/DisplayLib/actions/workflows/plugin.yml/badge.svg)](https://github.com/Pa-dej/DisplayLib/actions/workflows/plugin.yml) [![pages](https://github.com/Pa-dej/DisplayLib/actions/workflows/pages.yml/badge.svg)](https://github.com/Pa-dej/DisplayLib/actions/workflows/pages.yml) [![release](https://img.shields.io/github/v/release/Pa-dej/DisplayLib?label=release)](https://github.com/Pa-dej/DisplayLib/releases/latest)

DisplayLib создаёт экраны и эффекты частиц из display-сущностей для Paper 26.3. Экраны и эффекты описываются
конфигами Jumper (`.jmc`), поведение экранов — скриптами (`.jmp`). Визуальный редактор работает в браузере.

**Документация и редактор:** https://pa-dej.github.io/DisplayLib/ · редактор: https://pa-dej.github.io/DisplayLib/editor/

**Скачать плагин:** jar последнего релиза - на странице [Releases](https://github.com/Pa-dej/DisplayLib/releases/latest); сборка каждого коммита - артефакт `DisplayLib` в workflow `plugin`. Нужен Paper 26.3 и JDK 25.

```
plugin/    плагин (Gradle, JDK 25)      - см. plugin/README.md
web-ui/    редактор экранов и частиц (Vite + Vue 3 + Three.js)
docs/      сайт документации (VitePress)
skills/    skill для агентов, работающих с DisplayLib
```

## Вращение по X, Y и Z

- Виджеты, группы, фон экрана и анимации наведения настраиваются тремя слайдерами X, Y и Z. В `.jmc` углы задаются как `rotation: [20, 35, 10]` и применяются в порядке X → Y → Z.
- Для частиц есть три слайдера начального угла `rotation` и три слайдера скорости `spin`. Например, `animation = { rotation: [20, 35, 10], spin: [2, -4, 8] }`.
- Старое числовое `rotation` виджета по-прежнему задаёт поворот вокруг Z. У частиц сохраняются числа и диапазоны `[min, max]` вокруг `axis`. Из скрипта углы виджета задаются через `widget.rotation(x, y, z[, ticks])`.

## Сборка

```bash
./gradlew build                       # JDK 25, jar в plugin/build/libs/
cd web-ui && npm install && npm run dev
cd docs   && npm install && npm run dev
```

Корневая команда `gradlew build` также собирает `build/resourcepacks/DisplayLib.zip` для Minecraft 26.3.
Для локального копирования создайте в корне `gradle.properties` по образцу `gradle.properties.example`.
Параметр `pluginsDir` задаёт папку для JAR, `resourcePacksDir` — папку профиля для ZIP,
`resourcePackDir` — папку исходников пака (по умолчанию `resourcepack`). Чтобы отключить копирование
одного из файлов, уберите соответствующий путь назначения.

Включите DisplayLib.zip выше других паков с моделями топоров и откройте `/displaylib open demo_item_components`.
Слева будет обычный незеритовый топор, в центре огненный (`custom_model_data.floats[0] = 1001`),
справа ледяной (`item_model = nexo:northern_axe`). Пак содержит собственную тестовую модель для этого идентификатора.

При отправке тега `v3.2.0` GitHub Actions собирает `DisplayLib-26.3+3.2.0.jar` и прикладывает его к релизу. Версия плагина берётся из тега. Список изменений доступен в [CHANGELOG.md](CHANGELOG.md).
Сайт собирается workflow `pages` при изменениях в `docs/` или `web-ui/` (документация в корень, редактор в `/editor/`).

## Лицензия

MIT
