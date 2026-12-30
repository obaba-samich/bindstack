package io.github.obabasamich.bindstack.core;

import java.util.List;

/** Names of modifier keys. Combos don't care which side a modifier is on, so both sides share a token. */
public final class Modifiers {
    public static final String CTRL = "ctrl", SHIFT = "shift", ALT = "alt", SUPER = "super";
    /** In the order combos are written. */
    public static final List<String> ALL = List.of(CTRL, SHIFT, ALT, SUPER);

    private Modifiers() {
    }

    /** The token of a modifier key such as {@code key.keyboard.left.control}, or null for any other key. */
    public static String token(String key) {
        return switch (key) {
            case "key.keyboard.left.control", "key.keyboard.right.control" -> CTRL;
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> SHIFT;
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> ALT;
            case "key.keyboard.left.win", "key.keyboard.right.win" -> SUPER;
            default -> null;
        };
    }
}
