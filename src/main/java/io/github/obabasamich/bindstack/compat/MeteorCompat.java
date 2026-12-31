package io.github.obabasamich.bindstack.compat;

import io.github.obabasamich.bindstack.BindStack;
import io.github.obabasamich.bindstack.core.Action;
import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.Context;
import io.github.obabasamich.bindstack.core.Modifiers;
import io.github.obabasamich.bindstack.game.Keys;
import io.github.obabasamich.bindstack.game.Owners;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.lang.reflect.Modifier;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.List;

/**
 * The keybinds of Meteor Client and its addons, only to look at. Meteor has hundreds of modules, so only those with a
 * key are listed. It is read by name, not compiled against: its keybinds changed between Minecraft versions.
 */
public final class MeteorCompat {
    private static final String ID = "meteor-client", PACKAGE = "meteordevelopment.meteorclient.";
    private static final boolean LOADED = FabricLoader.getInstance().isModLoaded(ID);
    /** Whether something couldn't be read. */
    public static boolean warned;

    private MeteorCompat() {
    }

    /** A Meteor keybind as it was when the screen last asked. */
    private record MeteorAction(String id, String name, String category, String owner, String ownerName, List<Bind> binds,
                                boolean isDefault, boolean isListening) implements Action {
        @Override
        public Context context() {
            return Context.GAME;
        }

        @Override
        public boolean isMalilib() {
            return false;
        }

        @Override
        public boolean isViewOnly() {
            return true;
        }

        @Override
        public String label(Bind bind) {
            return Keys.label(bind);
        }
    }

    public static List<Action> actions() {
        List<Action> out = new ArrayList<>();
        if (!LOADED) {
            return out;
        }
        attempt(() -> {
            for (Object module : (Collection<?>) call(system("systems.modules.Modules"), "getAll")) {
                // Apart from each other: a broken addon shouldn't hide the rest
                attempt(() -> addModule(out, module));
            }
        });
        attempt(() -> {
            int i = 0;
            for (Object macro : (Iterable<?>) system("systems.macros.Macros")) {
                add(out, "macro/" + i++, String.valueOf(call(get(macro, "name"), "get")), "Macros", ID, call(get(macro, "keybind"), "get"), false, true);
            }
        });
        attempt(() -> addSettings(out, "hud", "HUD", "HUD", ID, get(system("systems.hud.Hud"), "settings"), true));
        // Meteor has no fixed order
        out.sort(Comparator.comparing(Action::category, String.CASE_INSENSITIVE_ORDER).thenComparing(Action::id));
        return out;
    }

    private interface Task {
        void run() throws ReflectiveOperationException;
    }

    // Another version of Meteor may look different; the rest of the screen works without it
    private static void attempt(Task task) {
        try {
            task.run();
        } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
            if (!warned) {
                BindStack.LOGGER.warn("Can't read some of Meteor Client's keybinds", e);
            }
            warned = true;
        }
    }

    private static void addModule(List<Action> out, Object module) throws ReflectiveOperationException {
        String id = (String) get(module, "name"), title = (String) get(module, "title");
        String category = String.valueOf(get(get(module, "category"), "name"));
        String type = module.getClass().getName(), owner = type.startsWith(PACKAGE) ? "" : Owners.ofClass(type);
        owner = owner.isEmpty() ? ID : owner;
        add(out, id, title, category, owner, get(module, "keybind"), false, true);
        // These only do something while the module is on
        addSettings(out, id, title, category, owner, get(module, "settings"), (boolean) call(module, "isActive"));
    }

    private static void addSettings(List<Action> out, String id, String title, String category, String owner, Object settings, boolean listening)
            throws ReflectiveOperationException {
        Class<?> type = Class.forName(PACKAGE + "settings.KeybindSetting");
        for (Object group : (Iterable<?>) settings) {
            for (Object setting : (Iterable<?>) group) {
                if (type.isInstance(setting) && (boolean) call(setting, "isVisible")) {
                    Object keybind = call(setting, "get");
                    add(out, id + "/" + get(setting, "name"), title + ": " + get(setting, "title"), category, owner, keybind,
                            keybind != null && keybind.equals(call(setting, "getDefaultValue")), listening);
                }
            }
        }
    }

    private static void add(List<Action> out, String id, String name, String category, String owner, Object keybind, boolean isDefault, boolean listening)
            throws ReflectiveOperationException {
        Bind bind = keybind == null ? null : bind(keybind);
        if (bind != null) {
            // Some modules have two settings with the same name
            String fullId = "meteor:" + id;
            long same = out.stream().filter(action -> action.id().equals(fullId) || action.id().startsWith(fullId + "#")).count();
            String number = same == 0 ? "" : String.valueOf(same + 1);
            out.add(new MeteorAction(number.isEmpty() ? fullId : fullId + "#" + number, (name + " " + number).trim(), category, owner, Owners.name(owner), List.of(bind), isDefault, listening));
        }
    }

    private static Bind bind(Object keybind) throws ReflectiveOperationException {
        if (!(boolean) call(keybind, "isSet")) {
            return null;
        }
        Object modifiers = field(keybind, "modifiers").get(keybind);
        InputConstants.Key key;
        List<String> held;
        if (modifiers instanceof Collection<?> names) {
            // Since 26.3: a Minecraft key and a set of an enum
            key = (InputConstants.Key) field(keybind, "key").get(keybind);
            held = names.stream().map(name -> switch (((Enum<?>) name).name()) {
                case "CONTROL" -> Modifiers.CTRL;
                case "SHIFT" -> Modifiers.SHIFT;
                case "ALT" -> Modifiers.ALT;
                default -> Modifiers.SUPER;
            }).toList();
        } else {
            // Before: the numbers of the key and the modifiers
            boolean keyboard = (boolean) call(keybind, "isKey");
            key = (keyboard ? InputConstants.Type.KEYBOARD : InputConstants.Type.MOUSE).getOrCreate((int) call(keybind, "getValue"));
            held = keyboard ? Keys.modifiers((int) modifiers) : List.of();
        }
        // Some addons use -1 for "no key" without Meteor noticing
        return key.equals(InputConstants.UNKNOWN) || key.getValue() < 0 ? null : Bind.of(key.getName(), held.toArray(String[]::new));
    }

    // ---- reflection ----

    private static Object system(String name) throws ReflectiveOperationException {
        return Class.forName(PACKAGE + name).getMethod("get").invoke(null);
    }

    private static Object call(Object target, String method) throws ReflectiveOperationException {
        Method found = target.getClass().getMethod(method);
        // For addon classes that aren't public
        found.setAccessible(true);
        return found.invoke(target);
    }

    // Modules can have settings called "name" or "keybind" of their own; the field of the base class is the one that counts
    private static Object get(Object target, String name) throws ReflectiveOperationException {
        Field found = null;
        for (Class<?> type = target.getClass(); type != null; type = type.getSuperclass()) {
            for (Field field : type.getDeclaredFields()) {
                if (field.getName().equals(name) && Modifier.isPublic(field.getModifiers())) {
                    found = field;
                }
            }
        }
        if (found == null) {
            throw new NoSuchFieldException(target.getClass().getName() + "." + name);
        }
        found.setAccessible(true);
        return found.get(target);
    }

    private static Field field(Object target, String name) throws ReflectiveOperationException {
        Field field = target.getClass().getDeclaredField(name);
        field.setAccessible(true);
        return field;
    }
}
