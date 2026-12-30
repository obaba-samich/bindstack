package io.github.obabasamich.bindstack.compat;

import fi.dy.masa.malilib.config.ConfigManager;
import fi.dy.masa.malilib.event.InputEventHandler;
import fi.dy.masa.malilib.hotkeys.IHotkey;
import fi.dy.masa.malilib.hotkeys.IKeybind;
import fi.dy.masa.malilib.hotkeys.IKeybindManager;
import fi.dy.masa.malilib.hotkeys.IKeybindProvider;
import fi.dy.masa.malilib.hotkeys.KeybindCategory;
import fi.dy.masa.malilib.hotkeys.KeybindMulti;
import io.github.obabasamich.bindstack.BindStack;
import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.Context;
import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.GameAction;
import io.github.obabasamich.bindstack.game.Hotkeys;
import io.github.obabasamich.bindstack.game.Keys;
import io.github.obabasamich.bindstack.game.Owners;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.ChatFormatting;

import java.util.ArrayList;
import java.util.Collection;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;

/** The hotkeys of MaLiLib mods (Litematica, MiniHUD, Tweakeroo...). Only loaded when MaLiLib is installed. */
public final class MalilibCompat implements Hotkeys.Provider, IKeybindProvider {
    // MaLiLib writes mouse buttons as negative numbers
    private static final int MOUSE_OFFSET = 100;
    // Extra binds by the hotkey they belong to: MaLiLib keybinds of their own that run the same callback
    private static Map<IKeybind, List<KeybindMulti>> extras = new IdentityHashMap<>();

    private MalilibCompat() {
    }

    public static Hotkeys.Provider create() {
        MalilibCompat compat = new MalilibCompat();
        InputEventHandler.getKeybindManager().registerKeybindProvider(compat);
        return compat;
    }

    public static List<KeybindMulti> extraBinds(Object keybind) {
        return extras.isEmpty() ? List.of() : extras.getOrDefault(keybind, List.of());
    }

    // Mods can list a hotkey in several categories; the first one counts
    private static Map<String, HotkeyAction> hotkeys() {
        Map<String, HotkeyAction> out = new LinkedHashMap<>();
        Map<IKeybind, Boolean> seen = new IdentityHashMap<>();
        for (KeybindCategory category : InputEventHandler.getKeybindManager().getKeybindCategories()) {
            String owner = Owners.byName(category.getModName());
            for (IHotkey hotkey : category.getHotkeys()) {
                String id = category.getModName() + "/" + category.getCategory() + "/" + hotkey.getName();
                if (seen.put(hotkey.getKeybind(), true) == null) {
                    out.putIfAbsent(id, new HotkeyAction(hotkey, id, category.getCategory(), owner, category.getModName()));
                }
            }
        }
        return out;
    }

    @Override
    public List<GameAction> actions() {
        return new ArrayList<>(hotkeys().values());
    }

    @Override
    public void refresh() {
        InputEventHandler.getKeybindManager().updateUsedKeys();
    }

    @Override
    public void save() {
        ((ConfigManager) ConfigManager.getInstance()).saveAllConfigs();
    }

    @Override
    public void tick() {
        extras.values().forEach(list -> list.forEach(IKeybind::tick));
    }

    @Override
    public void addHotkeys(IKeybindManager manager) {
    }

    // MaLiLib calls this whenever its keys may have changed
    @Override
    public void addKeysToMap(IKeybindManager manager) {
        Map<IKeybind, List<KeybindMulti>> found = new IdentityHashMap<>();
        Map<String, List<String>> saved = Binds.settings().malilib;
        if (!saved.isEmpty()) {
            Map<String, HotkeyAction> hotkeys = hotkeys();
            saved.forEach((id, keys) -> {
                HotkeyAction action = hotkeys.get(id);
                if (action != null && action.hotkey.getKeybind() instanceof KeybindMulti main) {
                    List<KeybindMulti> list = new ArrayList<>();
                    for (String text : keys) {
                        KeybindMulti extra = KeybindMulti.fromStorageString(text, main.getSettings());
                        // Mods recognise their hotkey by the keybind object, so they get the real one
                        extra.setCallback((keyAction, ignored) -> main.getCallback() != null && main.getCallback().onKeyAction(keyAction, main));
                        if (!extra.getKeys().isEmpty()) {
                            manager.addKeybindToMap(extra);
                            list.add(extra);
                        }
                    }
                    found.put(main, list);
                }
            });
        }
        extras = found;
    }

    private static String keyName(int code) {
        if (code >= 0) {
            return InputConstants.Type.KEYBOARD.getOrCreate(code).getName();
        }
        int button = code + MOUSE_OFFSET;
        String stored = storageName(code);
        // Below the mouse buttons MaLiLib has its own codes for the wheel and gamepads
        return button >= 0 && button < 32 ? InputConstants.Type.MOUSE.getOrCreate(button).getName() : Keys.MALILIB + stored;
    }

    private static String storageName(int code) {
        //? if >=26.3 {
        String name = KeybindMulti.getStorageStringForScanCode(code);
        //?} else
        /*String name = KeybindMulti.getStorageStringForKeyCode(code);*/
        return name == null ? "" : name;
    }

    private static String storageName(String key) {
        if (key.startsWith(Keys.MALILIB)) {
            return key.substring(Keys.MALILIB.length());
        }
        InputConstants.Key known = Keys.get(Keys.local(key));
        return storageName(known.getType() == InputConstants.Type.MOUSE ? known.getValue() - MOUSE_OFFSET : known.getValue());
    }

    private static Bind toBind(Collection<Integer> codes) {
        List<String> keys = codes.stream().map(MalilibCompat::keyName).toList();
        return new Bind(keys.subList(0, keys.size() - 1), keys.getLast());
    }

    private static String toStorage(Bind bind) {
        List<String> keys = new ArrayList<>(bind.held());
        keys.add(bind.key());
        return String.join(",", keys.stream().map(MalilibCompat::storageName).filter(name -> !name.isEmpty()).toList());
    }

    private record HotkeyAction(IHotkey hotkey, String id, String category, String owner, String ownerName) implements GameAction {
        @Override
        public String name() {
            String name = hotkey.getConfigGuiDisplayName();
            return name == null || name.isBlank() ? hotkey.getName() : ChatFormatting.stripFormatting(name);
        }

        @Override
        public Context context() {
            return switch (hotkey.getKeybind().getSettings().getContext()) {
                case INGAME -> Context.GAME;
                case GUI -> Context.GUI;
                case ANY -> Context.ANY;
            };
        }

        @Override
        public List<Bind> binds() {
            List<Bind> out = new ArrayList<>();
            for (String keys : save()) {
                List<Integer> codes = KeybindMulti.fromStorageString(keys, hotkey.getKeybind().getSettings()).getKeys();
                if (!codes.isEmpty()) {
                    out.add(toBind(codes));
                }
            }
            return out;
        }

        @Override
        public boolean isDefault() {
            return save().equals(defaults());
        }

        @Override
        public boolean isMalilib() {
            return true;
        }

        @Override
        public String label(Bind bind) {
            return Keys.label(bind);
        }

        @Override
        public void setBinds(List<Bind> binds) {
            load(binds.stream().map(MalilibCompat::toStorage).toList());
        }

        @Override
        public void reset() {
            load(defaults());
        }

        @Override
        public boolean takesChords() {
            return true;
        }

        @Override
        public List<String> save() {
            List<String> out = new ArrayList<>();
            String main = hotkey.getKeybind().getStringValue();
            if (!main.isEmpty()) {
                out.add(main);
            }
            out.addAll(Binds.settings().malilib.getOrDefault(id, List.of()));
            return out;
        }

        @Override
        public void load(List<String> binds) {
            List<String> list = new ArrayList<>(new LinkedHashSet<>(binds));
            list.removeIf(String::isBlank);
            hotkey.getKeybind().setValueFromString(list.isEmpty() ? "" : list.getFirst());
            if (list.size() > 1) {
                Binds.settings().malilib.put(id, List.copyOf(list.subList(1, list.size())));
            } else {
                Binds.settings().malilib.remove(id);
            }
        }

        @Override
        public List<String> defaults() {
            String keys = hotkey.getKeybind().getDefaultStringValue();
            return keys.isEmpty() ? List.of() : List.of(keys);
        }
    }
}
