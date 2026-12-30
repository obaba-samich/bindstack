package io.github.obabasamich.bindstack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Which actions a key press triggers. Rebuilt whenever a bind changes. */
public final class BindTable {
    private record Entry(String action, Set<String> held) {
    }

    private final Map<String, List<Entry>> byKey = new HashMap<>();
    private final Set<String> special = new HashSet<>();

    public BindTable(Map<String, List<Bind>> binds) {
        binds.forEach((action, list) -> {
            boolean combo = list.size() > 1;
            for (Bind bind : list) {
                combo |= !bind.held().isEmpty();
                byKey.computeIfAbsent(bind.key(), k -> new ArrayList<>()).add(new Entry(action, Set.copyOf(bind.held())));
            }
            if (combo) {
                list.forEach(bind -> special.add(bind.key()));
            }
        });
    }

    /** Whether Minecraft can't handle this key alone: a combo or an action with several binds uses it. */
    public boolean isSpecial(String key) {
        return special.contains(key);
    }

    /** The actions triggered by a key while these modifiers are held: those that ask for the most of them. */
    public Set<String> resolve(String key, Collection<String> held) {
        Set<String> modifiers = new HashSet<>(held);
        modifiers.remove(Modifiers.token(key));
        Set<String> best = new LinkedHashSet<>();
        int most = 0;
        for (Entry entry : byKey.getOrDefault(key, List.of())) {
            if (entry.held.size() < most || !modifiers.containsAll(entry.held)) {
                continue;
            }
            if (entry.held.size() > most) {
                most = entry.held.size();
                best.clear();
            }
            best.add(entry.action);
        }
        return best;
    }

    /** Every action with a bind on this key, whatever must be held with it. */
    public Set<String> actionsOn(String key) {
        Set<String> out = new LinkedHashSet<>();
        byKey.getOrDefault(key, List.of()).forEach(entry -> out.add(entry.action));
        return out;
    }
}
