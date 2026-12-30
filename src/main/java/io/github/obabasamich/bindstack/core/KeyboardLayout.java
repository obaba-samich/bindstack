package io.github.obabasamich.bindstack.core;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** Where the keys of a full-size US keyboard and a mouse are, in units of one key. */
public final class KeyboardLayout {
    public record Cap(String key, float x, float y, float w, float h) {
    }

    public static final float WIDTH = 26.25f;
    public static final float HEIGHT = 6.25f;
    public static final List<Cap> CAPS = build();

    private KeyboardLayout() {
    }

    // "name:width" is a key, a number alone is a gap
    private static void row(List<Cap> caps, float x, float y, String keys) {
        for (String item : keys.split(" ")) {
            if (item.matches("_[0-9.]+")) {
                x += Float.parseFloat(item.substring(1));
                continue;
            }
            String[] parts = item.split(":");
            float width = parts.length > 1 ? Float.parseFloat(parts[1]) : 1;
            caps.add(new Cap("key.keyboard." + parts[0], x, y, width, 1));
            x += width;
        }
    }

    private static List<Cap> build() {
        List<Cap> caps = new ArrayList<>();
        row(caps, 0, 0, "escape _1 f1 f2 f3 f4 _0.5 f5 f6 f7 f8 _0.5 f9 f10 f11 f12 _0.25 print.screen scroll.lock pause");
        row(caps, 0, 1.25f, "grave.accent 1 2 3 4 5 6 7 8 9 0 minus equal backspace:2 _0.25 insert home page.up _0.25 num.lock keypad.divide keypad.multiply keypad.subtract");
        row(caps, 0, 2.25f, "tab:1.5 q w e r t y u i o p left.bracket right.bracket backslash:1.5 _0.25 delete end page.down _0.25 keypad.7 keypad.8 keypad.9");
        row(caps, 0, 3.25f, "caps.lock:1.75 a s d f g h j k l semicolon apostrophe enter:2.25 _3.5 keypad.4 keypad.5 keypad.6");
        row(caps, 0, 4.25f, "left.shift:2.25 z x c v b n m comma period slash right.shift:2.75 _1.25 up _1.25 keypad.1 keypad.2 keypad.3");
        row(caps, 0, 5.25f, "left.control:1.25 left.win:1.25 left.alt:1.25 space:6.25 right.alt:1.25 right.win:1.25 menu:1.25 right.control:1.25 _0.25 left down right _0.25 keypad.0:2 keypad.decimal");
        caps.add(new Cap("key.keyboard.keypad.add", 21.5f, 2.25f, 1, 2));
        caps.add(new Cap("key.keyboard.keypad.enter", 21.5f, 4.25f, 1, 2));
        // Mouse: three buttons on top, side buttons below
        caps.add(new Cap("key.mouse.left", 22.75f, 1.25f, 1.25f, 2));
        caps.add(new Cap("key.mouse.middle", 24, 1.25f, 1, 2));
        caps.add(new Cap("key.mouse.right", 25, 1.25f, 1.25f, 2));
        caps.add(new Cap("key.mouse.5", 22.75f, 3.25f, 1.25f, 1));
        caps.add(new Cap("key.mouse.4", 22.75f, 4.25f, 1.25f, 1));
        caps.add(new Cap("key.mouse.6", 25, 3.25f, 1.25f, 1));
        caps.add(new Cap("key.mouse.7", 25, 4.25f, 1.25f, 1));
        caps.add(new Cap("key.mouse.8", 24, 5.25f, 1, 1));
        return Collections.unmodifiableList(caps);
    }
}
