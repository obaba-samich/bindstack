package io.github.obabasamich.bindstack.gui;

import io.github.obabasamich.bindstack.core.Action;
import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.Conflicts;
import io.github.obabasamich.bindstack.core.Context;
import io.github.obabasamich.bindstack.core.Settings;
import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.Hotkeys;
import io.github.obabasamich.bindstack.game.Owners;
import io.github.obabasamich.bindstack.game.Presets;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

/** Every action as of the last change, so drawing a frame doesn't have to ask the game again. */
final class Model {
    List<Action> actions = List.of();
    Map<String, List<Action>> conflicts = Map.of();
    boolean hasDebug;
    boolean presetModified;
    private Set<String> withCategories = Set.of();
    private Map<String, List<Bind>> binds = Map.of();
    private final Map<String, Integer> colors = new HashMap<>();

    void refresh() {
        Settings settings = Binds.settings();
        List<Action> all = new ArrayList<>(Hotkeys.all());
        all.addAll(Hotkeys.viewOnly());
        hasDebug = all.stream().anyMatch(action -> action.context() == Context.DEBUG);
        actions = all.stream().filter(action -> (settings.showMalilib || !action.isMalilib()) && (settings.showDebug || action.context() != Context.DEBUG)).toList();
        conflicts = Conflicts.of(actions);
        binds = new HashMap<>();
        actions.forEach(action -> binds.put(action.id(), action.binds()));
        presetModified = Presets.isModified();
        Map<String, Set<String>> categories = new HashMap<>();
        all.forEach(action -> categories.computeIfAbsent(action.owner(), k -> new HashSet<>()).add(action.category()));
        withCategories = new HashSet<>();
        for (Action action : all) {
            if (action.isMalilib() || action.isViewOnly() || categories.get(action.owner()).size() > 1) {
                withCategories.add(action.owner());
            }
        }
        // Colours go by the whole list, so the checkboxes don't change them
        Map<String, Integer> order = new LinkedHashMap<>();
        all.forEach(action -> order.putIfAbsent(action.owner(), order.size()));
        order.remove(Owners.MINECRAFT);
        colors.clear();
        colors.put(Owners.MINECRAFT, 0xFF7F8894);
        int i = 0;
        for (String owner : order.keySet()) {
            // Steps of the golden angle keep neighbours far apart
            colors.put(owner, hsv(i * 0.381966f + 0.02f, i % 2 == 0 ? 0.62f : 0.45f, i % 3 == 2 ? 0.62f : 0.82f));
            i++;
        }
    }

    private static int hsv(float hue, float saturation, float value) {
        return 0xFF000000 | java.awt.Color.HSBtoRGB(hue, saturation, value);
    }

    /** Whether the mod's categories get titles. Goes by the whole list, so searching doesn't change it. */
    boolean hasCategories(String owner) {
        return withCategories.contains(owner);
    }

    List<Bind> binds(Action action) {
        return binds.getOrDefault(action.id(), List.of());
    }

    int color(String owner) {
        return colors.getOrDefault(owner, 0xFF808080);
    }

    /** The actions that clash with this one bind. */
    List<Action> conflicts(Action action, Bind bind) {
        List<Action> others = conflicts.get(action.id());
        if (others == null) {
            return List.of();
        }
        Bind normal = bind.normalized();
        List<Action> out = new ArrayList<>();
        for (Action other : others) {
            if (binds(other).stream().anyMatch(b -> b.normalized().equals(normal))) {
                out.add(other);
            }
        }
        return out;
    }
}
