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

- У текста, спрайтов и предметов есть три угла в градусах. В редакторе они доступны в свойствах виджета. В `.jmc` используется `rotation: [20, 35, 10]` в порядке X → Y → Z. Старое `rotation: 10` по-прежнему вращает вокруг Z.
- В панели группы можно повернуть выбранные виджеты вокруг общего центра по любой из трёх осей. Плагин поворачивает зоны наведения вместе с виджетами. Из скрипта углы задаются через `widget.rotation(x, y, z[, ticks])`.
- Для частиц `animation.axis: [0, 1, 0]` задаёт ось Y для начального угла `rotation` и скорости `spin`. Можно выбрать X, Y, Z или задать свой вектор. По умолчанию используется Z.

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
