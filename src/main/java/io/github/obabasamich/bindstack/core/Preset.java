package io.github.obabasamich.bindstack.core;

import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/**
 * A saved set of binds.
 *
 * @param binds   key mapping name to its binds, as written by {@link Bind#toString}; an empty list means unbound
 * @param malilib MaLiLib hotkey id to its key strings, as MaLiLib writes them
 */
public record Preset(String name, Map<String, List<String>> binds, Map<String, List<String>> malilib) {
    public Preset {
        binds = Collections.unmodifiableMap(new TreeMap<>(binds));
        malilib = Collections.unmodifiableMap(new TreeMap<>(malilib));
    }

    public Preset withName(String newName) {
        return new Preset(newName, binds, malilib);
    }

    public boolean sameBinds(Preset other) {
        return binds.equals(other.binds) && malilib.equals(other.malilib);
    }
}
