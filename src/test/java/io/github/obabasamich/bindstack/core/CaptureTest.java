package io.github.obabasamich.bindstack.core;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class CaptureTest {
    static final String CTRL = "key.keyboard.left.control", SHIFT = "key.keyboard.left.shift", G = "key.keyboard.g", M = "key.keyboard.m";

    @Test
    void aPlainKeyBindsOnPress() {
        assertEquals(Bind.of(G), new Capture(false).press(G));
    }

    @Test
    void aComboBindsWhenTheRealKeyIsPressed() {
        Capture capture = new Capture(false);
        assertNull(capture.press(CTRL));
        assertNull(capture.press(SHIFT));
        assertEquals(List.of(CTRL, SHIFT), capture.keys());
        assertEquals(Bind.of(G, "ctrl", "shift"), capture.press(G));
    }

    @Test
    void aModifierAloneBindsOnRelease() {
        Capture capture = new Capture(false);
        assertNull(capture.press(CTRL));
        assertNull(capture.press(CTRL));
        assertEquals(Bind.of(CTRL), capture.release(CTRL));
        // The release of the click or key that started the capture is not part of it
        assertNull(new Capture(false).release("key.mouse.left"));
    }

    @Test
    void chordsTakeAnyKeysAndKeepTheirOrder() {
        Capture capture = new Capture(true);
        assertNull(capture.press(M));
        assertNull(capture.press(G));
        assertNull(capture.press(G));
        assertEquals(new Bind(List.of(M), G), capture.release(M));
    }

    @Test
    void chordsRememberWhichSideAModifierIsOn() {
        Capture capture = new Capture(true);
        capture.press(CTRL);
        capture.press(G);
        assertEquals(new Bind(List.of(CTRL), G), capture.release(G));
    }
}
