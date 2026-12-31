package io.github.obabasamich.bindstack.core;

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Sorts actions into mods, and each mod's actions into its categories. */
public final class Groups {
    /** One mod: its actions by category, each sorted by name. */
    public record Mod<A extends Action>(String owner, String name, Map<String, List<A>> categories) {
        public int size() {
            return categories.values().stream().mapToInt(List::size).sum();
        }
    }

    private Groups() {
    }

    /** Minecraft first, then mods by name. Categories stay in the order the game or the mod has them in. */
    public static <A extends Action> List<Mod<A>> of(Collection<A> actions) {
        Map<String, Mod<A>> mods = new LinkedHashMap<>();
        for (A action : actions) {
            mods.computeIfAbsent(action.owner(), owner -> new Mod<>(owner, action.ownerName(), new LinkedHashMap<>()))
                    .categories.computeIfAbsent(action.category(), category -> new ArrayList<>()).add(action);
        }
        List<Mod<A>> out = new ArrayList<>(mods.values());
        out.forEach(mod -> mod.categories.values().forEach(list -> list.sort(Comparator.comparing(Action::name, String.CASE_INSENSITIVE_ORDER))));
        out.sort(Comparator.<Mod<A>, Boolean>comparing(mod -> !mod.owner.equals("minecraft")).thenComparing(Mod::name, String.CASE_INSENSITIVE_ORDER));
        return out;
    }
}
