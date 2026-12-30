package io.github.obabasamich.bindstack.core;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.stream.Collectors;

/**
 * One way to trigger an action: a key, and what must be held with it.
 *
 * @param held modifier tokens ({@link Modifiers}); MaLiLib chords may also hold real keys, in the order they are pressed
 * @param key  Minecraft's name of the key or mouse button, such as {@code key.keyboard.g}
 */
public record Bind(List<String> held, String key) {
    public static final String UNBOUND = "key.keyboard.unknown";

    public Bind {
        held = List.copyOf(held);
    }

    public static Bind of(String key, String... modifiers) {
        return new Bind(sorted(Arrays.asList(modifiers)), key);
    }

    /** Reads {@code ctrl+shift+key.keyboard.g}. */
    public static Bind parse(String text) {
        String[] parts = text.split("\\+", -1);
        String key = parts[parts.length - 1];
        List<String> held = new ArrayList<>(Arrays.asList(parts).subList(0, parts.length - 1));
        if (!isKey(key) || !held.stream().allMatch(h -> Modifiers.ALL.contains(h) || isKey(h))) {
            throw new IllegalArgumentException("Not a key bind: " + text);
        }
        return new Bind(sorted(held), key);
    }

    private static boolean isKey(String name) {
        return name.matches("(key\\.(keyboard|mouse)|scancode)\\.[a-z0-9._-]+");
    }

    /** This bind with modifier keys on either side written as one token, for comparing binds. */
    public Bind normalized() {
        return new Bind(sorted(held.stream().map(h -> Modifiers.token(h) == null ? h : Modifiers.token(h)).toList()), key);
    }

    private static List<String> sorted(Collection<String> held) {
        List<String> out = new ArrayList<>(new LinkedHashSet<>(held));
        out.sort((a, b) -> Integer.compare(rank(a), rank(b)));
        return out;
    }

    // Modifiers first in a fixed order; other keys after them, in the order given
    private static int rank(String held) {
        int index = Modifiers.ALL.indexOf(held);
        return index < 0 ? Modifiers.ALL.size() : index;
    }

    /**
     * The binds an action really has. The primary key lives in options.txt, where other mods may change it; the saved
     * list adds its combo and the extra binds.
     */
    public static List<Bind> effective(String primaryKey, List<Bind> saved) {
        LinkedHashSet<Bind> out = new LinkedHashSet<>();
        boolean combo = saved != null && !saved.isEmpty() && saved.getFirst().key.equals(primaryKey);
        out.add(combo ? saved.getFirst() : of(primaryKey));
        if (saved != null) {
            out.addAll(saved.subList(Math.min(1, saved.size()), saved.size()));
        }
        return out.stream().filter(bind -> !bind.key.equals(UNBOUND)).collect(Collectors.toList());
    }

    @Override
    public String toString() {
        return held.isEmpty() ? key : String.join("+", held) + "+" + key;
    }
}
