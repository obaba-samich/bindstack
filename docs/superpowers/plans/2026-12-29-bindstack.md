# BindStack Implementation Plan

**Goal:** the mod in `../specs/2026-12-29-bindstack-design.md`, built inline (superpowers: executing-plans).

**Architecture:** `core/` is plain Java with unit tests (no Minecraft types). `game/` connects it to `KeyMapping` through
mixins. `compat/` holds MaLiLib (optional). `gui/` is one hand-drawn screen, so version differences stay in few places.

**Tech stack:** Stonecutter 0.10, Loom 1.19.7, Fabric API, JUnit 5, Java 25 (26.x) / 21 (1.21.x).

## Global constraints
- Mod id `bindstack`, package `io.github.obabasamich.bindstack`, GPL-free own code (MIT).
- MaLiLib, Mod Menu optional. No client crash if a config, preset or share code is broken.
- One commit per change. Never push.

## Tasks
1. **Scaffold**: Gradle, 26.3 first, `installToPrism` after each 26.3 build (path from ignored `local.properties`).
2. **core/Bind, BindTable**: `Bind(Set<Mod> mods, String key)`, `parse`/`toString` (`ctrl+key.keyboard.g`),
   `BindTable.resolve(key, mods)`, `isSpecial(key)`. Tests: specificity, plain fallback, modifier as trigger.
3. **core/HeldKeys**: `press(key, targets)`, `release(key)` → actions to raise/lower. Tests: two keys on one action,
   modifier released first, repeat press, release without press.
4. **core/Conflicts, Search, SortOrder**. Tests: debug context, same-mod defaults, `key:` `mod:` `cat:` `is:` tokens.
5. **core/Preset, PresetStore, ShareCode**. Tests: round trip, broken input, bomb limit, names unsafe as file names,
   backups limited to 10, share code of 200 actions with 20 changes < 2000 characters.
6. **game/**: mixins (`KeyMapping`, `KeyboardHandler`, `MouseHandler`, set screen), owners, config.
7. **gui/**: binds tab, capture, presets tab. 8. **compat/MaLiLib**: list, edit, extra binds, save.
9. **gui/ keyboard tab**. 10. **Self-test** in the real game, headless; look at screenshots.
11. **Ports** to 1.21.1, .3, .4, .5, .8, .10, .11, 26.1.2, 26.2, 26.4; self-test each. 12. **Review**, README, notes.

## Review focus
- Key released while a screen is open: the action must not stay stuck.
- Binding edited while held: nothing stays held.
- Preset names such as `../x`, `CON`, empty, or differing only by case.
- Preset from another mod set or Minecraft version: unknown entries are kept, not lost or crashed on.
- Window loses focus with keys held.
