package io.github.obabasamich.bindstack.core;

import java.util.ArrayList;
import java.util.List;

/** Turns key presses into a new bind while the player is setting one. */
public final class Capture {
    private final boolean chord;
    private final List<String> keys = new ArrayList<>();

    /** @param chord whether any keys can be held together, as MaLiLib allows, instead of modifiers and one key */
    public Capture(boolean chord) {
        this.chord = chord;
    }

    /** The keys held so far. */
    public List<String> keys() {
        return List.copyOf(keys);
    }

    /** Returns the finished bind, or null when more can follow. */
    public Bind press(String key) {
        if (keys.contains(key)) {
            return null;
        }
        if (chord || Modifiers.token(key) != null) {
            keys.add(key);
            return null;
        }
        return new Bind(keys, key).normalized();
    }

    /** Returns the finished bind, or null if this key wasn't part of it. */
    public Bind release(String key) {
        if (!keys.contains(key)) {
            return null;
        }
        if (chord) {
            return new Bind(keys.subList(0, keys.size() - 1), keys.getLast());
        }
        keys.remove(key);
        return new Bind(keys, key).normalized();
    }
}
