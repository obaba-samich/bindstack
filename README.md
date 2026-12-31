# BindStack

A better Key Binds screen for Minecraft (Fabric, client side). It replaces the normal one, so you open it the usual way.

- **Sorted by mod.** Every mod has its own group, split into categories such as Movement and Inventory. Click a title to fold it.
- **Search and sort.** Type a name, or `key:g`, `mod:litematica`. Show only conflicts, unbound or changed binds.
- **Several binds per action.** Press **+** to add another. Click a bind to change it, right-click to remove it.
- **Combos** such as Ctrl + G, also with mouse buttons. The most specific combo wins: with Ctrl held, Ctrl + G runs instead of G.
- **Presets** save everything: normal binds, combos, extra binds and MaLiLib hotkeys. Loading one can be undone.
  Optional: a preset per server or world, and sharing as a short compressed code or a file.
- **MaLiLib hotkeys** (Litematica, MiniHUD, Tweakeroo...) in the same list. They can have extra binds too.
- **Meteor Client** keybinds, addons and macros included, are listed too, but only to look at: change them in Meteor's own
  menu. Only modules with a key are shown, and presets never contain them.
- **Visual keyboard.** Shows which mod uses each key, what is free and what clashes, for every modifier.
- Checkboxes hide the MaLiLib hotkeys and the F3 debug keys.

Needs [Fabric API](https://modrinth.com/mod/fabric-api). Mod Menu, MaLiLib and Meteor Client are optional. It does the same job as
Controlling, so you don't need both.

## Versions

Minecraft 1.21 to 26.4. Debug keys can only be changed since 1.21.11, because Minecraft didn't allow it before.

## Files

Everything is in `config/bindstack`: `config.json`, one file per preset in `presets`, and the last ten replaced setups in
`backups`. The first key of each action stays in Minecraft's `options.txt`, so your keys survive removing the mod.

## Building

`./gradlew build` with Java 25 and 21 installed. Jars are in `versions/<version>-fabric/build/libs`.
`scripts/selftest.sh 26.3` plays through the mod in a hidden game; `all` tests every version.

A line `install.26.3=/path/to/mods` in `local.properties` copies the finished jar there after each build.

MIT license.
