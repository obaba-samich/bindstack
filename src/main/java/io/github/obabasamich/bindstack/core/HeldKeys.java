package io.github.obabasamich.bindstack.core;

import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.Map;
import java.util.Set;

/** Keys that are down and the actions each one started, so an action ends only when its last key is released. */
public final class HeldKeys {
    private final Map<String, Set<String>> down = new HashMap<>();

    /** Returns the actions that start now. A repeat of a key that is already down starts nothing. */
    public Set<String> press(String key, Set<String> targets) {
        if (down.containsKey(key)) {
            return Set.of();
        }
        Set<String> started = new LinkedHashSet<>(targets);
        down.values().forEach(started::removeAll);
        down.put(key, new LinkedHashSet<>(targets));
        return started;
    }

    public boolean isDown(String key) {
        return down.containsKey(key);
    }

    /** Whether any key holds the action. */
    public boolean holds(String action) {
        return down.values().stream().anyMatch(actions -> actions.contains(action));
    }

    /** The actions this key started when it was pressed. */
    public Set<String> targets(String key) {
        return down.getOrDefault(key, Set.of());
    }

    /** Returns the actions that end now. */
    public Set<String> release(String key) {
        Set<String> ended = down.remove(key);
        if (ended == null) {
            return Set.of();
        }
        down.values().forEach(ended::removeAll);
        return ended;
    }

    public void clear() {
        down.clear();
    }
}
