package io.github.obabasamich.bindstack.core;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/** Presets as one JSON file each, so they can be copied and shared, and backups of the binds a preset replaced. */
public final class PresetStore {
    private static final int BACKUPS = 10;
    private final Path folder;
    private final Path backups;

    public PresetStore(Path folder, Path backups) {
        this.folder = folder;
        this.backups = backups;
    }

    public Path folder() {
        return folder;
    }

    /** Sorted without regard to case. Files that can't be read are left out. */
    public List<String> names() throws IOException {
        return new ArrayList<>(files().keySet());
    }

    private Map<String, Path> files() throws IOException {
        Map<String, Path> out = new TreeMap<>(String.CASE_INSENSITIVE_ORDER.thenComparing(Comparator.naturalOrder()));
        for (Path file : jsonFiles(folder)) {
            try {
                out.putIfAbsent(read(file).name(), file);
            } catch (IOException ignored) {
                // Not a preset, or a broken one: leave the file alone
            }
        }
        return out;
    }

    private static List<Path> jsonFiles(Path folder) throws IOException {
        if (!Files.isDirectory(folder)) {
            return List.of();
        }
        try (Stream<Path> files = Files.list(folder)) {
            return files.filter(file -> file.getFileName().toString().endsWith(".json")).sorted().toList();
        }
    }

    /** Reads a preset from any file. */
    public static Preset read(Path file) throws IOException {
        String name = file.getFileName().toString();
        try {
            return Json.readPreset(JsonParser.parseString(Files.readString(file)), name.endsWith(".json") ? name.substring(0, name.length() - 5) : name);
        } catch (JsonParseException | IllegalStateException e) {
            throw new IOException("Not a preset: " + name, e);
        }
    }

    public Preset load(String name) throws IOException {
        Path file = files().get(name);
        if (file == null) {
            throw new NoSuchFileException(name);
        }
        return read(file);
    }

    public void save(Preset preset) throws IOException {
        if (preset.name().isBlank()) {
            throw new IllegalArgumentException("A preset needs a name");
        }
        Path existing = files().get(preset.name());
        Json.write(existing != null ? existing : folder.resolve(fileName(preset.name())), Json.PRETTY.toJson(Json.write(preset)));
    }

    public void rename(String from, String to) throws IOException {
        if (from.equals(to)) {
            return;
        }
        save(load(from).withName(to));
        delete(from);
    }

    public void delete(String name) throws IOException {
        Path file = files().get(name);
        if (file != null) {
            Files.delete(file);
        }
    }

    // Names that aren't plain get a hash, so "PvP" and "pvp" stay apart on every file system
    private static String fileName(String name) {
        String plain = name.toLowerCase(Locale.ROOT).replaceAll("[^a-z0-9 _-]", "_").strip();
        plain = plain.substring(0, Math.min(40, plain.length())).strip();
        boolean reserved = plain.matches("con|prn|aux|nul|com\\d|lpt\\d");
        return plain.equals(name) && !reserved ? plain + ".json" : plain + "-" + String.format("%08x", name.hashCode()) + ".json";
    }

    public void backup(Preset preset) throws IOException {
        List<Path> old = jsonFiles(backups);
        long last = old.isEmpty() ? 0 : number(old.getLast());
        Json.write(backups.resolve(String.format("%010d.json", last + 1)), Json.PRETTY.toJson(Json.write(preset)));
        for (int i = 0; i <= old.size() - BACKUPS; i++) {
            Files.delete(old.get(i));
        }
    }

    private static long number(Path file) {
        try {
            return Long.parseLong(file.getFileName().toString().replace(".json", ""));
        } catch (NumberFormatException e) {
            return 0;
        }
    }

    public boolean hasBackup() {
        try {
            return !jsonFiles(backups).isEmpty();
        } catch (IOException e) {
            return false;
        }
    }

    /** Removes and returns the newest backup, or null if there is none. */
    public Preset takeBackup() throws IOException {
        List<Path> files = jsonFiles(backups);
        if (files.isEmpty()) {
            return null;
        }
        Preset preset = read(files.getLast());
        Files.delete(files.getLast());
        return preset;
    }
}
