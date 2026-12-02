# DisplayLib

[![plugin](https://github.com/Pa-dej/DisplayLib/actions/workflows/plugin.yml/badge.svg)](https://github.com/Pa-dej/DisplayLib/actions/workflows/plugin.yml) [![pages](https://github.com/Pa-dej/DisplayLib/actions/workflows/pages.yml/badge.svg)](https://github.com/Pa-dej/DisplayLib/actions/workflows/pages.yml) [![release](https://img.shields.io/github/v/release/Pa-dej/DisplayLib?label=release)](https://github.com/Pa-dej/DisplayLib/releases/latest)

DisplayLib создаёт экраны и эффекты частиц из display-сущностей для Paper 1.21.11. Экраны и эффекты описываются
конфигами Jumper (`.jmc`), поведение экранов — скриптами (`.jmp`). Визуальный редактор работает в браузере.

**Документация и редактор:** https://pa-dej.github.io/DisplayLib/ · редактор: https://pa-dej.github.io/DisplayLib/editor/

**Скачать плагин:** jar последнего релиза - на странице [Releases](https://github.com/Pa-dej/DisplayLib/releases/latest); сборка каждого коммита - артефакт `DisplayLib` в workflow `plugin`. Нужен Paper 1.21.11 и JDK 21.

```
plugin/    плагин (Gradle, JDK 21)      - см. plugin/README.md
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
cd plugin && ./gradlew build          # jar в plugin/build/libs/
cd web-ui && npm install && npm run dev
cd docs   && npm install && npm run dev
```

Релиз плагина — тег `v<версия>` (`git tag v3.1.0 && git push origin v3.1.0`): workflow `plugin` собирает `DisplayLib-1.21.11+3.1.0.jar` (версия из тега) и прикладывает к GitHub Release с автосгенерированными заметками; что вошло — в [CHANGELOG.md](CHANGELOG.md).
Сайт собирается workflow `pages` при изменениях в `docs/` или `web-ui/` (документация в корень, редактор в `/editor/`).

## Лицензия

MIT
