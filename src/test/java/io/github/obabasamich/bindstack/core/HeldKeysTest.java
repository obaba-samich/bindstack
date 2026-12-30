package io.github.obabasamich.bindstack.core;

import org.junit.jupiter.api.Test;

import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class HeldKeysTest {
    private final HeldKeys held = new HeldKeys();

    @Test
    void anActionStaysHeldUntilEveryKeyIsReleased() {
        assertEquals(Set.of("jump"), held.press("space", Set.of("jump")));
        assertEquals(Set.of(), held.press("mouse4", Set.of("jump")));
        assertEquals(Set.of(), held.release("space"));
        assertEquals(Set.of("jump"), held.release("mouse4"));
    }

    @Test
    void aRepeatKeepsTheActionsOfTheFirstPress() {
        held.press("g", Set.of("combo"));
        // Ctrl was let go while G is still down: the repeat must not start the plain action
        assertEquals(Set.of(), held.press("g", Set.of("plain")));
        assertEquals(Set.of("combo"), held.targets("g"));
        assertEquals(Set.of("combo"), held.release("g"));
    }

    @Test
    void releaseWithoutPressDoesNothing() {
        assertEquals(Set.of(), held.release("g"));
    }

    @Test
    void clearForgetsEverything() {
        held.press("g", Set.of("a"));
        held.clear();
        assertEquals(Set.of(), held.release("g"));
        assertEquals(Set.of("a"), held.press("g", Set.of("a")));
    }
}
