package io.github.obabasamich.bindstack.core;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonArray;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;

import java.io.IOException;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Reading and writing the mod's files. */
final class Json {
    static final Gson PRETTY = new GsonBuilder().setPrettyPrinting().disableHtmlEscaping().create();
    static final Gson COMPACT = new GsonBuilder().disableHtmlEscaping().create();
    private static final String MALILIB_KEYS = "[A-Za-z0-9_, .-]*";

    private Json() {
    }

    /** Writes next to the file and swaps, so a crash can't leave half a file. */
    static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.toAbsolutePath().getParent());
        Path temp = file.resolveSibling(file.getFileName() + ".tmp");
        Files.writeString(temp, text);
        try {
            Files.move(temp, file, StandardCopyOption.ATOMIC_MOVE, StandardCopyOption.REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException e) {
            Files.move(temp, file, StandardCopyOption.REPLACE_EXISTING);
        }
    }

    static JsonObject write(Preset preset) {
        JsonObject out = new JsonObject();
        out.addProperty("name", preset.name());
        out.add("binds", COMPACT.toJsonTree(preset.binds()));
        out.add("malilib", COMPACT.toJsonTree(preset.malilib()));
        return out;
    }

    /** @throws JsonParseException if this isn't a preset */
    static Preset readPreset(JsonElement json, String fallbackName) {
        if (!json.isJsonObject()) {
            throw new JsonParseException("Not a preset");
        }
        JsonObject object = json.getAsJsonObject();
        JsonElement name = object.get("name");
        String text = name != null && name.isJsonPrimitive() ? name.getAsString().strip() : "";
        Map<String, List<String>> binds = readLists(object.get("binds"));
        for (List<String> list : binds.values()) {
            for (String bind : list) {
                try {
                    Bind.parse(bind);
                } catch (IllegalArgumentException e) {
                    throw new JsonParseException(e);
                }
            }
        }
        Map<String, List<String>> malilib = readLists(object.get("malilib"));
        if (!malilib.values().stream().allMatch(list -> list.stream().allMatch(keys -> keys.matches(MALILIB_KEYS)))) {
            throw new JsonParseException("Not a MaLiLib key");
        }
        return new Preset(text.isEmpty() ? fallbackName : text, binds, malilib);
    }

    static Map<String, List<String>> readLists(JsonElement json) {
        Map<String, List<String>> out = new LinkedHashMap<>();
        if (json == null || json.isJsonNull()) {
            return out;
        }
        if (!json.isJsonObject()) {
            throw new JsonParseException("Expected an object");
        }
        for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject().entrySet()) {
            if (!entry.getValue().isJsonArray()) {
                throw new JsonParseException("Expected a list for " + entry.getKey());
            }
            out.put(entry.getKey(), readStrings(entry.getValue().getAsJsonArray()));
        }
        return out;
    }

    static List<String> readStrings(JsonArray array) {
        List<String> out = new ArrayList<>();
        for (JsonElement item : array) {
            if (!item.isJsonPrimitive()) {
                throw new JsonParseException("Expected text");
            }
            out.add(item.getAsString());
        }
        return out;
    }
}
