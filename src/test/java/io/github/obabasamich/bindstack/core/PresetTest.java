package io.github.obabasamich.bindstack.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.*;

class PresetTest {
    @TempDir
    Path dir;

    static Preset preset(String name) {
        return new Preset(name, Map.of("key.jump", List.of("key.keyboard.space", "ctrl+key.keyboard.g"), "key.none", List.of()),
                Map.of("litematica/Generic/openGui", List.of("M", "LEFT_CONTROL,L")));
    }

    @Test
    void savesAndLoads() throws IOException {
        PresetStore store = new PresetStore(dir.resolve("presets"), dir.resolve("backups"));
        assertEquals(List.of(), store.names());
        store.save(preset("PvP"));
        store.save(preset("building ä/ö"));
        assertEquals(List.of("building ä/ö", "PvP"), store.names());
        assertEquals(preset("PvP"), store.load("PvP"));
        store.rename("PvP", "Fighting");
        assertEquals(List.of("building ä/ö", "Fighting"), store.names());
        assertEquals("Fighting", store.load("Fighting").name());
        store.delete("Fighting");
        assertEquals(List.of("building ä/ö"), store.names());
        assertThrows(IOException.class, () -> store.load("Fighting"));
    }

    @Test
    void oddNamesStayInTheFolderAndApart() throws IOException {
        PresetStore store = new PresetStore(dir.resolve("presets"), dir.resolve("backups"));
        List<String> names = List.of("../escape", "CON", "a", "A", "a?", "a*", ".hidden", "x".repeat(300));
        for (String name : names) {
            store.save(preset(name));
        }
        assertEquals(names.size(), store.names().size());
        for (String name : names) {
            assertEquals(name, store.load(name).name());
        }
        try (var files = Files.list(dir)) {
            assertEquals(1, files.count());
        }
        assertThrows(IllegalArgumentException.class, () -> store.save(preset("  ")));
    }

    @Test
    void brokenFilesAreSkippedNotFatal() throws IOException {
        PresetStore store = new PresetStore(dir.resolve("presets"), dir.resolve("backups"));
        store.save(preset("good"));
        Files.writeString(dir.resolve("presets/bad.json"), "{ nope");
        Files.writeString(dir.resolve("presets/list.json"), "[]");
        Files.writeString(dir.resolve("presets/wrong.json"), "{\"name\":\"wrong\",\"binds\":{\"key.jump\":5}}");
        assertEquals(List.of("good"), store.names());
        // A file without a name uses its file name
        Files.writeString(dir.resolve("presets/shared.json"), "{\"binds\":{}}");
        assertEquals(List.of("good", "shared"), store.names());
    }

    @Test
    void keepsTheLastTenBackups() throws IOException {
        PresetStore store = new PresetStore(dir.resolve("presets"), dir.resolve("backups"));
        assertNull(store.takeBackup());
        for (int i = 0; i < 13; i++) {
            store.backup(new Preset("backup " + i, Map.of(), Map.of()));
        }
        try (var files = Files.list(dir.resolve("backups"))) {
            assertEquals(10, files.count());
        }
        assertEquals("backup 12", store.takeBackup().name());
        assertEquals("backup 11", store.takeBackup().name());
    }

    private static List<ShareCode.Known> known(int count) {
        List<ShareCode.Known> out = new ArrayList<>();
        for (int i = 0; i < count; i++) {
            out.add(new ShareCode.Known("key.somemod" + i % 40 + ".action_" + i, "somemod" + i % 40, false, List.of("key.keyboard." + (char) ('a' + i % 26))));
        }
        return out;
    }

    @Test
    void aShareCodeBringsBackTheSameBinds() throws Exception {
        List<ShareCode.Known> known = new ArrayList<>(known(200));
        known.add(new ShareCode.Known("litematica/Generic/openGui", "litematica", true, List.of("M")));
        Map<String, List<String>> binds = new LinkedHashMap<>();
        for (int i = 0; i < 200; i++) {
            binds.put(known.get(i).id(), i % 10 == 0 ? List.of("ctrl+key.keyboard.g", "key.mouse.4") : known.get(i).defaults());
        }
        Preset preset = new Preset("My setup ✓", binds, Map.of("litematica/Generic/openGui", List.of("LEFT_CONTROL,M")));
        String code = ShareCode.encode(ShareCode.shrink(preset, known));
        assertTrue(code.startsWith("BS1:"), code);
        assertTrue(code.length() < 1000, "code has " + code.length() + " characters");
        assertEquals(preset, ShareCode.expand(ShareCode.decode(code), known));
        // Pasted out of a chat: quoted, wrapped and with spaces around it
        assertEquals(preset, ShareCode.expand(ShareCode.decode(" ```\n" + code.substring(0, 50) + "\n" + code.substring(50) + "``` "), known));
    }

    @Test
    void importLeavesModsTheSenderDidNotHaveAlone() throws Exception {
        ShareCode.Known mine = new ShareCode.Known("key.mine", "minemod", false, List.of("key.keyboard.z"));
        ShareCode.Known both = new ShareCode.Known("key.both", "both", false, List.of("key.keyboard.b"));
        Preset sent = new Preset("s", Map.of("key.both", List.of("key.keyboard.b"), "key.theirs", List.of("key.keyboard.t")), Map.of());
        Preset got = ShareCode.expand(ShareCode.decode(ShareCode.encode(ShareCode.shrink(sent, List.of(both)))), List.of(mine, both));
        assertEquals(Map.of("key.both", List.of("key.keyboard.b"), "key.theirs", List.of("key.keyboard.t")), got.binds());
    }

    @Test
    void brokenCodesGiveAClearError() {
        String good = ShareCode.encode(new ShareCode.Shared("x", java.util.Set.of(), Map.of("key.jump", List.of("key.keyboard.g")), Map.of()));
        for (String code : List.of("", "hello", "BS1:", "BS1:!!!!", "BS9:" + good.substring(4), good.substring(0, good.length() - 6), "BS1:" + "A".repeat(400))) {
            assertThrows(ShareCode.InvalidCode.class, () -> ShareCode.decode(code), code);
        }
        Random random = new Random(1);
        for (int i = 0; i < 500; i++) {
            char[] chars = good.toCharArray();
            chars[4 + random.nextInt(chars.length - 4)] = (char) ('A' + random.nextInt(26));
            try {
                ShareCode.decode(new String(chars));
            } catch (ShareCode.InvalidCode expected) {
                // Anything else would crash the game
            }
        }
    }

    @Test
    void aTinyCodeCannotFillTheMemory() {
        String bomb = ShareCode.pack("{\"name\":\"" + "a".repeat(5_000_000) + "\"}");
        assertTrue(bomb.length() < 20_000);
        assertThrows(ShareCode.InvalidCode.class, () -> ShareCode.decode(bomb));
    }
}
