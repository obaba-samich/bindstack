package io.github.obabasamich.bindstack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class Conflicts {
    private record Combo(Set<String> held, String key) {
    }

    private Conflicts() {
    }

    /** Action id to the actions it clashes with. Actions without a clash are left out. */
    public static Map<String, List<Action>> of(Collection<? extends Action> actions) {
        Map<Combo, List<Action>> byCombo = new HashMap<>();
        for (Action action : actions) {
            for (Bind bind : action.binds()) {
                Bind normal = bind.normalized();
                List<Action> users = byCombo.computeIfAbsent(new Combo(Set.copyOf(normal.held()), normal.key()), k -> new ArrayList<>());
                if (!users.contains(action)) {
                    users.add(action);
                }
            }
        }
        Map<String, List<Action>> out = new LinkedHashMap<>();
        for (List<Action> users : byCombo.values()) {
            for (Action a : users) {
                for (Action b : users) {
                    if (a != b && clash(a, b)) {
                        List<Action> others = out.computeIfAbsent(a.id(), k -> new ArrayList<>());
                        if (!others.contains(b)) {
                            others.add(b);
                        }
                    }
                }
            }
        }
        return out;
    }

    public static boolean clash(Action a, Action b) {
        // A mod that ships two actions on one key means it
        boolean intended = a.isDefault() && b.isDefault() && a.owner().equals(b.owner());
        return !intended && a.context().overlaps(b.context());
    }
}
