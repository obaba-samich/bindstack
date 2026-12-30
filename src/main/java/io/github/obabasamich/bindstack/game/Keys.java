package io.github.obabasamich.bindstack.game;

import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.Modifiers;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** Minecraft's keys by name. */
public final class Keys {
    /** Prefix for inputs only MaLiLib knows, such as the mouse wheel. */
    public static final String MALILIB = "malilib:";
    // SDL (26.3) calls these two keys something else than GLFW did
    private static final Map<String, String> RENAMED = Map.of(
            "key.keyboard.menu", "key.keyboard.application", "key.keyboard.application", "key.keyboard.menu",
            "key.keyboard.keypad.decimal", "key.keyboard.keypad.period", "key.keyboard.keypad.period", "key.keyboard.keypad.decimal");

    private Keys() {
    }

    /** The key with this name, or {@link InputConstants#UNKNOWN} if this Minecraft version doesn't have it. */
    public static InputConstants.Key get(String name) {
        try {
            return InputConstants.getKey(name);
        } catch (IllegalArgumentException | IndexOutOfBoundsException e) {
            return InputConstants.UNKNOWN;
        }
    }

    /** The name this Minecraft version uses for the physical key, for binds that come from another version. */
    public static String local(String name) {
        String other = RENAMED.get(name);
        //? if >=26.3 {
        boolean sdl = true;
        //?} else {
        /*boolean sdl = false;
        *///?}
        boolean sdlName = name.endsWith(".application") || name.endsWith(".period");
        return other != null && sdlName != sdl ? other : name;
    }

    public static boolean isKeyboard(InputConstants.Key key) {
        return key.getType() != InputConstants.Type.MOUSE;
    }

    /** Whether the key is physically down right now. Mouse buttons aren't checked. */
    public static boolean isDown(InputConstants.Key key) {
        if (!isKeyboard(key) || key.equals(InputConstants.UNKNOWN)) {
            return false;
        }
        //? if >=26.3 {
        return InputConstants.isKeyDown(key.getValue());
        //?} elif >=1.21.9 {
        /*return InputConstants.isKeyDown(Minecraft.getInstance().getWindow(), key.getValue());
        *///?} else {
        /*return InputConstants.isKeyDown(Minecraft.getInstance().getWindow().getWindow(), key.getValue());
        *///?}
    }

    /** Modifier tokens in the bits of a key or mouse event. */
    public static List<String> modifiers(int bits) {
        //? if >=26.3 {
        int shift = InputConstants.MOD_SHIFT, ctrl = InputConstants.MOD_CONTROL, alt = InputConstants.MOD_ALT, win = InputConstants.MOD_SUPER;
        //?} else {
        /*int shift = 1, ctrl = 2, alt = 4, win = 8;
        *///?}
        List<String> out = new ArrayList<>(4);
        if ((bits & ctrl) != 0) out.add(Modifiers.CTRL);
        if ((bits & shift) != 0) out.add(Modifiers.SHIFT);
        if ((bits & alt) != 0) out.add(Modifiers.ALT);
        if ((bits & win) != 0) out.add(Modifiers.SUPER);
        return out;
    }

    public static List<String> physicalModifiers() {
        List<String> out = new ArrayList<>(4);
        for (String name : List.of("control", "shift", "alt", "win")) {
            for (String side : List.of("left", "right")) {
                String key = "key.keyboard." + side + "." + name;
                if (isDown(get(key)) && !out.contains(Modifiers.token(key))) {
                    out.add(Modifiers.token(key));
                }
            }
        }
        return out;
    }

    public static String label(Bind bind) {
        StringBuilder out = new StringBuilder();
        bind.held().forEach(held -> out.append(name(held)).append(" + "));
        return out.append(name(bind.key())).toString();
    }

    public static String name(String key) {
        return switch (key) {
            case Modifiers.CTRL -> "Ctrl";
            case Modifiers.SHIFT -> "Shift";
            case Modifiers.ALT -> Util.getPlatform() == Util.OS.OSX ? "Option" : "Alt";
            case Modifiers.SUPER -> Util.getPlatform() == Util.OS.OSX ? "Cmd" : "Super";
            default -> {
                if (key.startsWith(MALILIB)) {
                    yield key.substring(MALILIB.length());
                }
                InputConstants.Key known = get(key);
                yield known.equals(InputConstants.UNKNOWN) ? Component.translatable("bindstack.unknown_key").getString() : known.getDisplayName().getString();
            }
        };
    }
}
