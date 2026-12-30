# BindStack design

A client-side Fabric mod that replaces Minecraft's Key Binds screen with one that does everything: search and
conflict tools like Controlling, several binds per action, key combos, presets, MaLiLib hotkeys in the same list, and
a visual keyboard.

**Why:** today this takes four mods (Controlling, Multi Key Bindings, SaveMyKeybinds, MaLiLib's own config screens)
that don't know about each other, so nobody can tell which key is free.

## Decided by the user
- Fabric only; 1.21.x and 26.x, with 26.3 first. Every 26.3 build is put in the "mr man new" Prism instance.
- A bind is a key or a combo like Ctrl+G. A `+` button adds more binds to the same action; any of them triggers it.
- Presets save and load every bind: primary, extra, combos and MaLiLib hotkeys.
- Auto-switch per server/world and import/export exist as options, not forced on. Clipboard codes are compressed.
- MaLiLib hotkeys sit in the keybind menu. A checkbox shows or hides the debug keybinds.
- An optional visual keyboard shows which mod uses each key and which keys are free.

## Approaches
1. **Own screen + own dispatch only where needed (chosen).** Vanilla keeps handling every key that has nothing special.
   Keys used by an extra bind or a combo go through our resolver. Mods that touch `KeyMapping` keep working.
2. Extend `KeyBindsScreen` and its list, like Controlling. Those classes change in nearly every version (11 ports), and
   `+` chips, tabs and the keyboard don't fit the list.
3. Replace all key dispatch. Simplest rules, but every mod that hooks `KeyMapping` would be at risk.

## Behaviour (my calls, unless listed above)
- **Combo rule:** pressing a key triggers the binds with the most held modifiers that match. With Ctrl held, `G` triggers
  Ctrl+G if some action has it; otherwise plain `G` still works (sprinting with Ctrl must not break `W`).
- An action stays held until every key holding it is released. Letting go of Ctrl first doesn't stop a held combo.
- The primary bind's key still lives in `options.txt`. Removing the mod leaves working plain binds.
- **Capture:** click a bind, press keys. A modifier alone binds when released. Esc clears the bind (as in vanilla); on
  `+` it cancels. Right-click a bind removes it. MaLiLib hotkeys accept any set of keys, as MaLiLib does.
- **Conflicts:** same trigger and same held keys, in contexts that overlap. Debug binds only fire with F3, so they only
  conflict with each other. Two untouched defaults of the same mod don't count.
- **Owner of a bind:** category namespace, then a mod id in the bind's name, then who created it (call stack).
- **Presets:** a preset is one JSON file. Actions a preset doesn't mention stay as they are. Loading first writes a backup
  (last 10 kept), and "Undo" brings it back.
- **Auto-switch (off by default):** a server address or world folder points to a preset, with an optional fallback.
- **Share code:** `BS1:` + base64url(deflate). Holds only changed binds plus the list of covered mods; on import, unlisted
  actions of covered mods go to default. Input is size-limited and validated; bad codes change nothing.
- **Keyboard:** ANSI layout with numpad and mouse buttons. Colour = mod, striped when several share a key, red outline =
  conflict, plain = free. Ctrl/Shift/Alt buttons show that layer. Clicking a key lists its actions.
- Controlling may stay installed: BindStack's screen wins.

## Limits
- Mods with private keybind systems (Meteor modules, for example) don't show up.
- 1.21–1.21.8 have no debug keybinds (F3 combos are hard-coded there), so the checkbox is hidden.
