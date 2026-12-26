---
name: displaylib
description: Создание, объяснение и оптимизация экранов, меню, виджетов, частиц и партиклов DisplayLib для Minecraft Paper. Используй для паков Jumper (.jmc, .jmp), кликов, анимаций, Java API, диагностики и оценки нагрузки эффектов DisplayLib.
---

# DisplayLib

Для быстрого старта или работы без репозитория открой только нужный пример. Оба файла содержат готовый Jumper-конфиг, объяснение механики и способ проверки.

- [Экраны и клики](references/screens.md) — приватное меню, публичные панели, статичные виджеты и обработчики.
- [Частицы и нагрузка](references/particles.md) — всплеск, непрерывный след, расчёт пика, интерполяция и оптимизация.

Если просят объяснить механику, разбери один пример на языке пользователя. При оптимизации сначала определи, что нужно сохранить в эффекте, сколько запусков пересекается и кто их видит. Сравни исходный и предложенный варианты при одинаковых условиях. Явно отметь допущения и визуальные компромиссы.

Help the user make working DisplayLib content. Use the project's documentation as the source of truth: in a DisplayLib checkout read only the relevant files under `docs/`; elsewhere use the corresponding pages at `https://pa-dej.github.io/DisplayLib/`. Do not rely on an MCP server.

| Task | Read in the DisplayLib checkout |
|---|---|
| First setup and examples | `docs/guide/getting-started.md`, `docs/guide/examples.md` |
| Screens, widgets, clicks, morph | `docs/reference/screen.md` |
| Particle render, emitter, motion, animation | `docs/reference/particles.md` |
| Screen scripts, API, policy | `docs/reference/script.md` |
| Another plugin's content folder | `docs/guide/packs.md` |
| Game commands and Java API | `docs/guide/commands.md` |
| Visual editor and load meter | `docs/guide/editor.md` |

## Content packs

The main pack is `plugins/DisplayLib/`. Another plugin may own `plugins/<PluginName>/` with `screens/<id>.jmc`, `particles/<id>.jmc`, `scripts/<id>.jmp`, and its own `scripts.jma`. `config.jmc` belongs to the main DisplayLib pack. The filename is `scripts.jma`, not `policy.jma`. Register a plugin pack with `ContentPacks.register(this)` in `onEnable` and `depend: [DisplayLib]`, or add its folder name to `dyn packs` in the main `config.jmc`. Use one method unless the project requires otherwise. IDs are shared across packs, so choose distinctive IDs. Scripts and their policy are resolved within the screen's pack; check `docs/guide/packs.md` before linking across packs.

## Authoring and checking

- Find the target pack and read nearby existing files before editing. Preserve comments, expressions, and project conventions. Match the `.jmc` ID and script references to the intended files. Use documented keys and example syntax; don't invent a field because a similar UI framework has one.
- For screens, account for private versus public use, click handlers, `switchTo`, widget types, and whether a paired `.jmp` script is needed. For scripts, check the pack's `scripts.jma` before relying on Java or Bukkit APIs.
- For particles, choose `render`, `emitter`, `motion`, and `animation` settings based on the requested visual effect and audience. Check `viewers` and the launch API when visibility matters.
- Validate screens in game with `/displaylib validate`; use `/displaylib reload` after changes when hot reload is insufficient. The commands require the permissions listed in `docs/guide/commands.md`. Check effects in game as well as in the editor.
- When load matters, use the editor's load meter and vary its player and simultaneous-launch assumptions. Compare the reported server, network, and client costs and the cheaper particle alternatives. Treat these values as estimates, not measured TPS or FPS. If the editor is unavailable, explain qualitative cost drivers without inventing a numeric score.

The skill is guidance. Use the agent's ordinary file tools to make requested changes in an accessible project, and report which files were changed and how the result was checked.
