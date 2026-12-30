package io.github.obabasamich.bindstack.core;

import com.google.gson.JsonArray;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;

import java.io.ByteArrayOutputStream;
import java.nio.ByteBuffer;
import java.nio.charset.StandardCharsets;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.zip.CRC32;
import java.util.zip.DataFormatException;
import java.util.zip.Deflater;
import java.util.zip.Inflater;

/**
 * A preset as one short line of text for the clipboard: only the binds that differ from the defaults, compressed.
 * Mods the sender has are listed, so the receiver can put the binds that aren't mentioned back to their defaults.
 */
public final class ShareCode {
    private static final String PREFIX = "BS1:";
    private static final int MAX_CODE = 200_000;
    private static final int MAX_TEXT = 1_000_000;
    // Text that codes are likely to contain, most common last. Part of the format: changing it breaks every BS1 code
    private static final byte[] DICTIONARY = ("minihud tweakeroo itemscroller litematica Generic Hotkeys LEFT_SHIFT,LEFT_ALT,LEFT_CONTROL,BUTTON_"
            + "keypad.enter page.down page.up caps.lock right.control left.control left.shift left.alt grave.accent backslash "
            + "key.hotbar.key.swapOffhand key.pickItem key.sprint key.sneak key.attack key.use key.jump key.inventory key.drop "
            + "key.mouse.middle key.mouse.right key.mouse.left key.mouse.5 key.mouse.4 {\"name\":\"\",\"mods\":[\"minecraft\",\"fabric\"],"
            + "\"malilib\":{},\"binds\":{\"key.\":[],\"key.\":[\"shift+key.keyboard.\"],\"key.\":[\"alt+key.keyboard.\"],\"key.\":[\"ctrl+key.keyboard.\"],"
            + "\"key.\":[\"key.mouse.\"],\"key.\":[\"key.keyboard.\",\"key.keyboard.\"],\"key.\":[\"key.keyboard.\"]}}").getBytes(StandardCharsets.UTF_8);

    /** An action of this game: its id, its mod and its default binds. */
    public record Known(String id, String owner, boolean malilib, List<String> defaults) {
    }

    /** @param mods mods whose unmentioned binds are at their defaults */
    public record Shared(String name, Set<String> mods, Map<String, List<String>> binds, Map<String, List<String>> malilib) {
    }

    public static final class InvalidCode extends Exception {
        InvalidCode(String message, Throwable cause) {
            super(message, cause);
        }
    }

    private ShareCode() {
    }

    public static Shared shrink(Preset preset, Collection<Known> known) {
        // Leaving a default out only works if the whole mod is in the preset
        Set<String> mods = new TreeSet<>();
        Set<String> incomplete = new HashSet<>();
        for (Known action : known) {
            Map<String, List<String>> from = action.malilib ? preset.malilib() : preset.binds();
            (from.containsKey(action.id) ? mods : incomplete).add(action.owner);
        }
        mods.removeAll(incomplete);
        Map<String, List<String>> binds = new LinkedHashMap<>(preset.binds()), malilib = new LinkedHashMap<>(preset.malilib());
        for (Known action : known) {
            if (mods.contains(action.owner)) {
                (action.malilib ? malilib : binds).remove(action.id, action.defaults);
            }
        }
        return new Shared(preset.name(), mods, binds, malilib);
    }

    public static Preset expand(Shared shared, Collection<Known> known) {
        Map<String, List<String>> binds = new HashMap<>(), malilib = new HashMap<>();
        for (Known action : known) {
            if (shared.mods.contains(action.owner)) {
                (action.malilib ? malilib : binds).put(action.id, action.defaults);
            }
        }
        binds.putAll(shared.binds);
        malilib.putAll(shared.malilib);
        return new Preset(shared.name, binds, malilib);
    }

    public static String encode(Shared shared) {
        JsonObject json = Json.write(new Preset(shared.name, shared.binds, shared.malilib));
        json.add("mods", Json.COMPACT.toJsonTree(shared.mods));
        return pack(Json.COMPACT.toJson(json));
    }

    static String pack(String text) {
        byte[] input = text.getBytes(StandardCharsets.UTF_8);
        CRC32 crc = new CRC32();
        crc.update(input);
        Deflater deflater = new Deflater(Deflater.BEST_COMPRESSION, true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            deflater.setDictionary(DICTIONARY);
            deflater.setInput(input);
            deflater.finish();
            byte[] buffer = new byte[4096];
            while (!deflater.finished()) {
                out.write(buffer, 0, deflater.deflate(buffer));
            }
        } finally {
            deflater.end();
        }
        out.writeBytes(ByteBuffer.allocate(4).putInt((int) crc.getValue()).array());
        return PREFIX + Base64.getUrlEncoder().withoutPadding().encodeToString(out.toByteArray());
    }

    private static String unpack(String code) throws DataFormatException {
        byte[] bytes = Base64.getUrlDecoder().decode(code);
        if (bytes.length < 5) {
            throw new DataFormatException("too short");
        }
        Inflater inflater = new Inflater(true);
        ByteArrayOutputStream out = new ByteArrayOutputStream();
        try {
            inflater.setDictionary(DICTIONARY);
            inflater.setInput(bytes, 0, bytes.length - 4);
            byte[] buffer = new byte[4096];
            while (!inflater.finished()) {
                int count = inflater.inflate(buffer);
                if (count == 0 && !inflater.finished()) {
                    throw new DataFormatException("cut off");
                }
                out.write(buffer, 0, count);
                if (out.size() > MAX_TEXT) {
                    throw new DataFormatException("too big");
                }
            }
        } finally {
            inflater.end();
        }
        CRC32 crc = new CRC32();
        crc.update(out.toByteArray());
        if ((int) crc.getValue() != ByteBuffer.wrap(Arrays.copyOfRange(bytes, bytes.length - 4, bytes.length)).getInt()) {
            throw new DataFormatException("damaged");
        }
        return out.toString(StandardCharsets.UTF_8);
    }

    public static Shared decode(String text) throws InvalidCode {
        if (text.length() > MAX_CODE) {
            throw new InvalidCode("too long", null);
        }
        // Chats add quotes and line breaks
        String code = text.replaceAll("[\\s`]", "");
        if (!code.startsWith(PREFIX)) {
            throw new InvalidCode("not a BindStack code", null);
        }
        try {
            JsonObject json = JsonParser.parseString(unpack(code.substring(PREFIX.length()))).getAsJsonObject();
            Preset preset = Json.readPreset(json, "Imported");
            Set<String> mods = new TreeSet<>(Json.readStrings(json.has("mods") ? json.getAsJsonArray("mods") : new JsonArray()));
            return new Shared(preset.name(), mods, preset.binds(), preset.malilib());
        } catch (DataFormatException | JsonParseException | IllegalArgumentException | IllegalStateException | ClassCastException e) {
            throw new InvalidCode("damaged code", e);
        }
    }
}
