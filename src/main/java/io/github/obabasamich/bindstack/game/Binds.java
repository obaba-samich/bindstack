package io.github.obabasamich.bindstack.game;

import io.github.obabasamich.bindstack.BindStack;
import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.BindTable;
import io.github.obabasamich.bindstack.core.HeldKeys;
import io.github.obabasamich.bindstack.core.PresetStore;
import io.github.obabasamich.bindstack.core.Settings;
import io.github.obabasamich.bindstack.mixin.KeyMappingAccessor;
import io.github.obabasamich.bindstack.mixin.ToggleKeyMappingAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.ToggleKeyMapping;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The binds of every key mapping, and what a key press triggers. Minecraft handles keys that have nothing special about
 * them; keys used by a combo or by an action with several binds are handled here.
 */
public final class Binds {
    private static final Path FOLDER = FabricLoader.getInstance().getConfigDir().resolve(BindStack.ID);
    public static final PresetStore PRESETS = new PresetStore(FOLDER.resolve("presets"), FOLDER.resolve("backups"));
    private static final Settings SETTINGS = loadSettings();
    private static final HeldKeys HELD = new HeldKeys();
    private static BindTable table;
    // From the event being handled, so it matches the key press even when the game lags
    private static List<String> modifiers = List.of();

    private Binds() {
    }

    private static Settings loadSettings() {
        try {
            return Settings.load(FOLDER.resolve("config.json"));
        } catch (IOException e) {
            BindStack.LOGGER.error("Can't read the config; using the defaults", e);
            return new Settings();
        }
    }

    public static Settings settings() {
        return SETTINGS;
    }

    public static void saveSettings() {
        try {
            SETTINGS.save(FOLDER.resolve("config.json"));
        } catch (IOException e) {
            BindStack.LOGGER.error("Can't save the config", e);
        }
    }

    public static void started() {
        changed();
        if (Hotkeys.MALILIB != null) {
            Hotkeys.MALILIB.refresh();
        }
    }

    public static void tick() {
        if (Hotkeys.MALILIB != null) {
            Hotkeys.MALILIB.tick();
        }
    }

    // ---- the binds of an action ----

    public static List<Bind> of(KeyMapping mapping) {
        return Bind.effective(mapping.saveString(), saved(mapping.getName()));
    }

    private static List<Bind> saved(String action) {
        List<String> texts = SETTINGS.binds.get(action);
        if (texts == null) {
            return null;
        }
        List<Bind> out = new ArrayList<>();
        for (String text : texts) {
            try {
                out.add(Bind.parse(text));
            } catch (IllegalArgumentException e) {
                // Keep the place: the first bind is the primary one
                out.add(Bind.of(Bind.UNBOUND));
            }
        }
        return out;
    }

    /** Changes the binds in memory; {@link #commit} makes them work and saves them. */
    public static void set(KeyMapping mapping, List<Bind> binds) {
        Set<Bind> usable = new LinkedHashSet<>();
        for (Bind bind : binds) {
            Bind local = new Bind(bind.held(), Keys.local(bind.key()));
            if (!Keys.get(local.key()).equals(InputConstants.UNKNOWN)) {
                usable.add(local);
            }
        }
        List<Bind> list = List.copyOf(usable);
        mapping.setKey(list.isEmpty() ? InputConstants.UNKNOWN : Keys.get(list.getFirst().key()));
        if (list.size() > 1 || !list.isEmpty() && !list.getFirst().held().isEmpty()) {
            SETTINGS.binds.put(mapping.getName(), list.stream().map(Bind::toString).toList());
        } else {
            SETTINGS.binds.remove(mapping.getName());
        }
    }

    public static void commit() {
        // An action must not stay held because its key now does something else
        KeyMapping.releaseAll();
        KeyMapping.resetMapping();
        Minecraft.getInstance().options.save();
        saveSettings();
    }

    // ---- called from the mixins ----

    /** The key mappings or their keys changed. */
    public static void changed() {
        table = null;
    }

    private static BindTable table() {
        if (table == null) {
            Map<String, List<Bind>> binds = new HashMap<>();
            KeyMappingAccessor.bindstack$all().forEach((name, mapping) -> binds.put(name, of(mapping)));
            table = new BindTable(binds);
        }
        return table;
    }

    public static void setModifiers(List<String> held) {
        modifiers = held;
    }

    /** Returns false when Minecraft should handle the key itself. */
    public static boolean setKey(InputConstants.Key key, boolean down) {
        String name = key.getName();
        if (HELD.isDown(name)) {
            // Even if the binds changed since: what this key started has to end
            if (!down) {
                setDown(HELD.release(name), false);
            }
            return true;
        }
        if (!table().isSpecial(name)) {
            return false;
        }
        if (down) {
            setDown(HELD.press(name, table().resolve(name, modifiers)), true);
        } else {
            Set<String> ended = new LinkedHashSet<>(table().actionsOn(name));
            ended.removeIf(HELD::holds);
            setDown(ended, false);
        }
        return true;
    }

    private static void setDown(Set<String> actions, boolean down) {
        for (String action : actions) {
            KeyMapping mapping = KeyMappingAccessor.bindstack$all().get(action);
            if (mapping != null) {
                mapping.setDown(down);
            }
        }
    }

    /** Returns false when Minecraft should handle the key itself. */
    public static boolean click(InputConstants.Key key) {
        String name = key.getName();
        if (!HELD.isDown(name) && !table().isSpecial(name)) {
            return false;
        }
        for (String action : HELD.isDown(name) ? HELD.targets(name) : table().resolve(name, modifiers)) {
            if (KeyMappingAccessor.bindstack$all().get(action) instanceof KeyMappingAccessor mapping) {
                mapping.bindstack$setClickCount(mapping.bindstack$getClickCount() + 1);
            }
        }
        return true;
    }

    /** Whether this key triggers the mapping, or null when Minecraft's own answer is right. */
    public static Boolean matches(KeyMapping mapping, InputConstants.Key key) {
        return table().isSpecial(key.getName()) ? table().resolve(key.getName(), modifiers).contains(mapping.getName()) : null;
    }

    public static void releasedAll() {
        HELD.clear();
    }

    /** A screen closed: like Minecraft does for its own binds, take up the keys that are already down. */
    public static void takeUpHeldKeys() {
        modifiers = Keys.physicalModifiers();
        KeyMappingAccessor.bindstack$all().forEach((name, mapping) -> {
            List<Bind> binds = of(mapping);
            boolean toggles = mapping instanceof ToggleKeyMapping toggle && ((ToggleKeyMappingAccessor) toggle).bindstack$needsToggle().getAsBoolean();
            if (toggles || binds.stream().noneMatch(bind -> table().isSpecial(bind.key()))) {
                return;
            }
            boolean down = false;
            for (Bind bind : binds) {
                if (Keys.isDown(Keys.get(bind.key())) && table().resolve(bind.key(), modifiers).contains(name)) {
                    HELD.press(bind.key(), table().resolve(bind.key(), modifiers));
                    down = true;
                }
            }
            mapping.setDown(down);
        });
    }
}
