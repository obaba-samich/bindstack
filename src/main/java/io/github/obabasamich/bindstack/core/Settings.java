package io.github.obabasamich.bindstack.core;

import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.TreeMap;

/** The mod's options and the parts of the current binds that options.txt can't hold. */
public final class Settings {
    public boolean showMalilib = true;
    public boolean showDebug = false;
    public SortOrder sort = SortOrder.CATEGORY;
    /** Whether presets can be shared through the clipboard and files. */
    public boolean sharing = true;
    /** Whether joining a place loads its preset. */
    public boolean autoSwitch = false;
    /** The preset loaded last, or empty. */
    public String preset = "";
    /** The preset for places without their own, or empty to keep the binds. */
    public String fallback = "";
    /** {@code server:address} or {@code world:folder} to preset name. */
    public Map<String, String> places = new TreeMap<>();
    /** All binds of actions with a combo or more than one bind; the first is the primary one. */
    public Map<String, List<String>> binds = new TreeMap<>();
    /** Extra binds of MaLiLib hotkeys, as MaLiLib writes keys. */
    public Map<String, List<String>> malilib = new TreeMap<>();

    /** Never fails: a file that can't be read is kept as {@code .broken} and the defaults are used. */
    public static Settings load(Path file) throws IOException {
        if (!Files.exists(file)) {
            return new Settings();
        }
        try {
            Settings settings = Json.PRETTY.fromJson(Files.readString(file), Settings.class);
            if (settings != null) {
                settings.repair();
                return settings;
            }
        } catch (IOException | JsonParseException | IllegalStateException e) {
            Files.copy(file, file.resolveSibling(file.getFileName() + ".broken"), StandardCopyOption.REPLACE_EXISTING);
        }
        return new Settings();
    }

    // Gson leaves out what it doesn't know and accepts nulls
    private void repair() {
        sort = sort == null ? SortOrder.CATEGORY : sort;
        preset = Objects.requireNonNullElse(preset, "");
        fallback = Objects.requireNonNullElse(fallback, "");
        places = clean(places);
        binds = clean(binds);
        malilib = clean(malilib);
    }

    private static <T> Map<String, T> clean(Map<String, T> map) {
        Map<String, T> out = new TreeMap<>();
        if (map != null) {
            map.forEach((key, value) -> {
                if (value != null && !(value instanceof List<?> list && list.stream().anyMatch(Objects::isNull))) {
                    out.put(key, value);
                }
            });
        }
        return out;
    }

    public void save(Path file) throws IOException {
        Json.write(file, Json.PRETTY.toJson(this));
    }

    /** The same server can be written with capitals or the default port. */
    public static String place(String place) {
        return place.startsWith("server:") ? place.toLowerCase(Locale.ROOT).replaceFirst(":25565$", "") : place;
    }

    /** The preset to load on joining a place, or empty to keep the binds. */
    public String presetFor(String place) {
        return autoSwitch ? places.getOrDefault(place(place), fallback) : "";
    }
}
