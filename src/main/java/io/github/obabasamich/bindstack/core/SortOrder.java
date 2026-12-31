package io.github.obabasamich.bindstack.core;

import java.util.Comparator;

public enum SortOrder {
    MOD, NAME, NAME_REVERSED, KEY;

    public SortOrder next() {
        return values()[(ordinal() + 1) % values().length];
    }

    /** How to sort the list, or null for {@link #MOD}, which {@link Groups} takes care of. */
    public Comparator<Action> comparator() {
        Comparator<Action> name = Comparator.comparing(Action::name, String.CASE_INSENSITIVE_ORDER);
        return switch (this) {
            case MOD -> null;
            case NAME -> name;
            case NAME_REVERSED -> name.reversed();
            case KEY -> Comparator.<Action, Boolean>comparing(action -> action.binds().isEmpty())
                    .thenComparing(action -> action.binds().isEmpty() ? "" : keyName(action), String.CASE_INSENSITIVE_ORDER)
                    .thenComparing(name);
        };
    }

    // By the key itself first, so Ctrl + G comes right after G
    private static String keyName(Action action) {
        String label = action.label(action.binds().getFirst());
        return label.substring(label.lastIndexOf(" + ") < 0 ? 0 : label.lastIndexOf(" + ") + 3) + " " + label;
    }
}
