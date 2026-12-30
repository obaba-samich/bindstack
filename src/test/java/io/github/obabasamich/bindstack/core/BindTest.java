package io.github.obabasamich.bindstack.core;

import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class BindTest {
    static final String G = "key.keyboard.g", W = "key.keyboard.w", LCTRL = "key.keyboard.left.control";

    @Test
    void writesAndReadsCombos() {
        Bind bind = Bind.of(G, "shift", "ctrl");
        assertEquals("ctrl+shift+key.keyboard.g", bind.toString());
        assertEquals(bind, Bind.parse("shift+ctrl+key.keyboard.g"));
        assertEquals(Bind.of(G), Bind.parse(G));
    }

    @Test
    void rejectsBrokenText() {
        for (String text : List.of("", "+", "ctrl+", "ctrl", "ctrl++key.keyboard.g", "banana")) {
            assertThrows(IllegalArgumentException.class, () -> Bind.parse(text), text);
        }
    }

    @Test
    void sidesOfAModifierCountAsTheSameHeldKey() {
        assertEquals(Bind.of(G, "ctrl"), new Bind(List.of("key.keyboard.right.control"), G).normalized());
        assertEquals("alt", Modifiers.token("key.keyboard.left.alt"));
        assertEquals("super", Modifiers.token("key.keyboard.right.win"));
        assertNull(Modifiers.token(G));
    }

    @Test
    void effectiveBindsFollowThePrimaryKeyInOptions() {
        List<Bind> saved = List.of(Bind.of(G, "ctrl"), Bind.of(W));
        assertEquals(saved, Bind.effective(G, saved));
        // Another mod or options.txt changed the primary key: the old combo no longer applies to it
        assertEquals(List.of(Bind.of("key.keyboard.h"), Bind.of(W)), Bind.effective("key.keyboard.h", saved));
        // An unbound primary leaves only the extra binds
        assertEquals(List.of(Bind.of(W)), Bind.effective(Bind.UNBOUND, saved));
        assertEquals(List.of(), Bind.effective(Bind.UNBOUND, null));
        assertEquals(List.of(Bind.of(W)), Bind.effective(W, List.of(Bind.of(W), Bind.of(W))));
    }

    @Test
    void theMostSpecificBindWins() {
        BindTable table = new BindTable(java.util.Map.of(
                "plain", List.of(Bind.of(G)), "combo", List.of(Bind.of(G, "ctrl")),
                "both", List.of(Bind.of(G, "ctrl", "shift")), "walk", List.of(Bind.of(W))));
        assertEquals(Set.of("plain"), table.resolve(G, Set.of()));
        assertEquals(Set.of("combo"), table.resolve(G, Set.of("ctrl")));
        assertEquals(Set.of("both"), table.resolve(G, Set.of("ctrl", "shift")));
        assertEquals(Set.of("plain"), table.resolve(G, Set.of("alt")));
        // Sprinting with Ctrl must not break walking
        assertEquals(Set.of("walk"), table.resolve(W, Set.of("ctrl")));
    }

    @Test
    void aModifierCanBeTheKeyItself() {
        BindTable table = new BindTable(java.util.Map.of("sprint", List.of(Bind.of(LCTRL)), "x", List.of(Bind.of(LCTRL, "shift"))));
        assertEquals(Set.of("sprint"), table.resolve(LCTRL, Set.of("ctrl")));
        assertEquals(Set.of("x"), table.resolve(LCTRL, Set.of("ctrl", "shift")));
    }

    @Test
    void onlyKeysWithCombosOrExtraBindsAreSpecial() {
        BindTable table = new BindTable(java.util.Map.of(
                "jump", List.of(Bind.of("key.keyboard.space")), "two", List.of(Bind.of(G), Bind.of(W)),
                "combo", List.of(Bind.of("key.keyboard.x", "alt"))));
        assertFalse(table.isSpecial("key.keyboard.space"));
        assertTrue(table.isSpecial(G));
        assertTrue(table.isSpecial(W));
        assertTrue(table.isSpecial("key.keyboard.x"));
        assertEquals(Set.of("two"), table.actionsOn(W));
    }
}
