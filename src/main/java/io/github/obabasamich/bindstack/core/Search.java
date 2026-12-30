package io.github.obabasamich.bindstack.core;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** The search box: plain words, and {@code key:}, {@code mod:}, {@code cat:} and {@code is:} filters. */
public final class Search {
    private interface Term {
        boolean matches(Action action, boolean conflict);
    }

    private static final Pattern TOKEN = Pattern.compile("(\\w+):(?=\\s|$)|(?:(\\w+):)?(?:\"([^\"]*)\"?|(\\S+))");

    private final List<Term> terms = new ArrayList<>();

    private Search() {
    }

    public static Search parse(String query) {
        Search search = new Search();
        Matcher matcher = TOKEN.matcher(query.toLowerCase(Locale.ROOT));
        while (matcher.find()) {
            // A filter without a value yet, such as "key:", is ignored while the player is still typing
            String value = matcher.group(3) != null ? matcher.group(3) : matcher.group(4);
            if (value != null && !value.isBlank()) {
                search.terms.add(term(matcher.group(2), value));
            }
        }
        return search;
    }

    private static Term term(String filter, String value) {
        return switch (filter == null ? "" : filter) {
            case "" -> (action, conflict) -> contains(action.name(), value) || contains(action.category(), value)
                    || contains(action.ownerName(), value);
            case "key" -> (action, conflict) -> action.binds().stream().anyMatch(bind -> usesKeys(action.label(bind), value));
            case "mod" -> (action, conflict) -> contains(action.ownerName(), value) || contains(action.owner(), value);
            case "cat", "category" -> (action, conflict) -> contains(action.category(), value);
            case "is" -> (action, conflict) -> switch (value) {
                case "conflict", "conflicts", "conflicting" -> conflict;
                case "unbound", "none" -> action.binds().isEmpty();
                case "bound" -> !action.binds().isEmpty();
                case "changed", "modified" -> !action.isDefault();
                case "multi", "multiple" -> action.binds().size() > 1;
                case "debug" -> action.context() == Context.DEBUG;
                case "malilib" -> action.isMalilib();
                default -> false;
            };
            default -> (action, conflict) -> contains(action.name(), filter + ":" + value);
        };
    }

    private static boolean contains(String text, String part) {
        return text.toLowerCase(Locale.ROOT).contains(part);
    }

    // Every key asked for must be in the bind. One letter means that key, more letters a part of its name.
    private static boolean usesKeys(String label, String wanted) {
        List<String> keys = List.of(label.toLowerCase(Locale.ROOT).split(" \\+ "));
        for (String want : wanted.split("\\+")) {
            String part = want.trim();
            if (!part.isEmpty() && keys.stream().noneMatch(key -> part.length() == 1 ? key.equals(part) : key.contains(part))) {
                return false;
            }
        }
        return true;
    }

    public boolean matches(Action action, boolean conflict) {
        return terms.stream().allMatch(term -> term.matches(action, conflict));
    }
}
