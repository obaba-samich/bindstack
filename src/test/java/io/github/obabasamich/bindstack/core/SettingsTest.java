package io.github.obabasamich.bindstack.core;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SettingsTest {
    @TempDir
    Path dir;

    @Test
    void startsWithTheDefaultsAndSaves() throws IOException {
        Path file = dir.resolve("bindstack/config.json");
        Settings settings = Settings.load(file);
        assertTrue(settings.showMalilib && settings.sharing);
        assertFalse(settings.showDebug || settings.autoSwitch);
        settings.showDebug = true;
        settings.sort = SortOrder.KEY;
        settings.binds.put("key.jump", List.of("ctrl+key.keyboard.g"));
        settings.places.put("server:play.example.net", "PvP");
        settings.save(file);
        Settings again = Settings.load(file);
        assertTrue(again.showDebug);
        assertEquals(SortOrder.KEY, again.sort);
        assertEquals(settings.binds, again.binds);
        assertEquals(settings.places, again.places);
    }

    @Test
    void aBrokenFileIsKeptAsideAndDefaultsAreUsed() throws IOException {
        Path file = dir.resolve("config.json");
        Files.writeString(file, "{ \"showDebug\": tru");
        assertFalse(Settings.load(file).showDebug);
        assertTrue(Files.exists(dir.resolve("config.json.broken")));
        Files.writeString(file, "{ \"sort\": \"NOPE\", \"binds\": null, \"places\": {\"a\": null}, \"showDebug\": true }");
        Settings settings = Settings.load(file);
        assertTrue(settings.showDebug);
        assertEquals(SortOrder.CATEGORY, settings.sort);
        assertTrue(settings.binds.isEmpty() && settings.places.isEmpty());
    }

    @Test
    void picksThePresetForAPlace() {
        Settings settings = new Settings();
        settings.places.put("server:play.example.net", "PvP");
        settings.fallback = "Normal";
        assertEquals("", settings.presetFor("server:play.example.net"));
        settings.autoSwitch = true;
        assertEquals("PvP", settings.presetFor("server:Play.Example.net:25565"));
        assertEquals("Normal", settings.presetFor("world:New World"));
        settings.fallback = "";
        assertEquals("", settings.presetFor("world:New World"));
    }
}
