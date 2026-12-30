package io.github.obabasamich.bindstack.game;

import io.github.obabasamich.bindstack.BindStack;
import io.github.obabasamich.bindstack.core.Preset;
import io.github.obabasamich.bindstack.core.ShareCode;

import java.io.IOException;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/** Saving the current binds as a preset and loading one. */
public final class Presets {
    // The loaded preset as saved, to tell whether the binds changed since
    private static Preset active;

    private Presets() {
    }

    public static Preset current(String name) {
        Map<String, List<String>> binds = new HashMap<>(), malilib = new HashMap<>();
        for (GameAction action : Hotkeys.all()) {
            (action.isMalilib() ? malilib : binds).put(action.presetId(), action.save());
        }
        return new Preset(name, binds, malilib);
    }

    public static List<ShareCode.Known> known() {
        return Hotkeys.all().stream().map(action -> new ShareCode.Known(action.presetId(), action.owner(), action.isMalilib(), action.defaults())).toList();
    }

    public static List<String> names() {
        try {
            return Binds.PRESETS.names();
        } catch (IOException e) {
            BindStack.LOGGER.error("Can't list the presets", e);
            return List.of();
        }
    }

    /** Saves the current binds under this name and makes it the active preset. */
    public static void save(String name) throws IOException {
        Preset preset = current(name);
        try {
            // Keep the binds of mods that aren't installed right now
            Preset old = Binds.PRESETS.load(name);
            Map<String, List<String>> binds = new HashMap<>(old.binds()), malilib = new HashMap<>(old.malilib());
            binds.putAll(preset.binds());
            malilib.putAll(preset.malilib());
            preset = new Preset(name, binds, malilib);
        } catch (IOException e) {
            // A new preset
        }
        Binds.PRESETS.save(preset);
        setActive(preset);
    }

    private static void setActive(Preset preset) {
        active = preset;
        Binds.settings().preset = preset == null ? "" : preset.name();
        Binds.saveSettings();
    }

    public static void load(String name) throws IOException {
        Preset preset = Binds.PRESETS.load(name);
        if (differs(preset)) {
            Binds.PRESETS.backup(current(Binds.settings().preset));
            apply(preset);
        }
        setActive(preset);
    }

    /** Puts back the binds from before the last preset was loaded. Returns false if there is nothing to undo. */
    public static boolean undo() throws IOException {
        Preset backup = Binds.PRESETS.takeBackup();
        if (backup == null) {
            return false;
        }
        apply(backup);
        Preset saved = null;
        try {
            saved = Binds.PRESETS.load(backup.name());
        } catch (IOException e) {
            // The preset from back then is gone, or there was none
        }
        setActive(saved);
        return true;
    }

    private static void apply(Preset preset) {
        boolean malilibChanged = false;
        for (GameAction action : Hotkeys.all()) {
            List<String> binds = (action.isMalilib() ? preset.malilib() : preset.binds()).get(action.presetId());
            if (binds != null && !binds.equals(action.save())) {
                action.load(binds);
                malilibChanged |= action.isMalilib();
            }
        }
        Hotkeys.commit(malilibChanged);
    }

    /** Whether the binds differ from the active preset. False without an active preset. */
    public static boolean isModified() {
        String name = Binds.settings().preset;
        if (name.isEmpty()) {
            return false;
        }
        if (active == null || !active.name().equals(name)) {
            try {
                active = Binds.PRESETS.load(name);
            } catch (IOException e) {
                setActive(null);
                return false;
            }
        }
        return differs(active);
    }

    private static boolean differs(Preset preset) {
        for (GameAction action : Hotkeys.all()) {
            List<String> binds = (action.isMalilib() ? preset.malilib() : preset.binds()).get(action.presetId());
            if (binds != null && !binds.equals(action.save())) {
                return true;
            }
        }
        return false;
    }

    public static void rename(String from, String to) throws IOException {
        Binds.PRESETS.rename(from, to);
        var settings = Binds.settings();
        settings.places.replaceAll((place, preset) -> preset.equals(from) ? to : preset);
        settings.fallback = settings.fallback.equals(from) ? to : settings.fallback;
        settings.preset = settings.preset.equals(from) ? to : settings.preset;
        active = null;
        Binds.saveSettings();
    }

    public static void delete(String name) throws IOException {
        Binds.PRESETS.delete(name);
        var settings = Binds.settings();
        settings.places.values().removeIf(name::equals);
        settings.fallback = settings.fallback.equals(name) ? "" : settings.fallback;
        settings.preset = settings.preset.equals(name) ? "" : settings.preset;
        active = null;
        Binds.saveSettings();
    }

    /** A name based on this one that no preset has yet. */
    public static String freeName(String wanted) {
        List<String> names = names();
        String name = wanted;
        for (int i = 2; names.contains(name); i++) {
            name = wanted + " " + i;
        }
        return name;
    }

    public static String exportCode(String name) throws IOException {
        return ShareCode.encode(ShareCode.shrink(Binds.PRESETS.load(name), known()));
    }

    /** Adds a shared preset without loading it. Returns its name. */
    public static String importCode(String code) throws IOException, ShareCode.InvalidCode {
        return add(ShareCode.expand(ShareCode.decode(code), known()));
    }

    public static String add(Preset preset) throws IOException {
        Preset named = preset.withName(freeName(preset.name().isBlank() ? "Imported" : preset.name()));
        Binds.PRESETS.save(named);
        return named.name();
    }
}
