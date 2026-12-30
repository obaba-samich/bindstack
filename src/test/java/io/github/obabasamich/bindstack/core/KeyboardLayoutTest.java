package io.github.obabasamich.bindstack.core;

import org.junit.jupiter.api.Test;

import java.util.HashSet;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class KeyboardLayoutTest {
    @Test
    void everyKeyIsThereOnceAndNothingOverlaps() {
        List<KeyboardLayout.Cap> caps = KeyboardLayout.CAPS;
        Set<String> keys = new HashSet<>();
        for (KeyboardLayout.Cap cap : caps) {
            assertTrue(keys.add(cap.key()), cap.key());
            assertTrue(cap.x() >= 0 && cap.y() >= 0 && cap.x() + cap.w() <= KeyboardLayout.WIDTH + 0.001 && cap.y() + cap.h() <= KeyboardLayout.HEIGHT + 0.001, cap.key());
        }
        for (KeyboardLayout.Cap a : caps) {
            for (KeyboardLayout.Cap b : caps) {
                boolean apart = a == b || a.x() + a.w() <= b.x() + 0.001 || b.x() + b.w() <= a.x() + 0.001 || a.y() + a.h() <= b.y() + 0.001 || b.y() + b.h() <= a.y() + 0.001;
                assertTrue(apart, a.key() + " overlaps " + b.key());
            }
        }
        assertEquals(104 + 8, caps.size());
        for (String key : List.of("a", "f12", "left.win", "keypad.enter", "up", "space", "grave.accent", "backslash", "menu")) {
            assertTrue(keys.contains("key.keyboard." + key), key);
        }
        assertTrue(keys.contains("key.mouse.left") && keys.contains("key.mouse.8"));
    }
}
