package io.github.obabasamich.bindstack.game;

import io.github.obabasamich.bindstack.compat.MalilibCompat;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Every action in the game, from Minecraft, mods and MaLiLib. */
public final class Hotkeys {
    /** Another system of hotkeys next to Minecraft's. */
    public interface Provider {
        List<GameAction> actions();

        /** Applies the extra binds in the settings. */
        void refresh();

        void save();

        void tick();
    }

    /** Null when MaLiLib isn't installed. */
    public static final Provider MALILIB = FabricLoader.getInstance().isModLoaded("malilib") ? MalilibCompat.create() : null;

    private Hotkeys() {
    }

    /** In the order the game shows them: key mappings by category, then MaLiLib's by mod. */
    public static List<GameAction> all() {
        KeyMapping[] mappings = Minecraft.getInstance().options.keyMappings.clone();
        Arrays.sort(mappings);
        List<GameAction> out = new ArrayList<>();
        for (KeyMapping mapping : mappings) {
            out.add(KeyAction.of(mapping));
        }
        if (MALILIB != null) {
            out.addAll(MALILIB.actions());
        }
        return out;
    }

    /** Makes changed binds work and saves them. */
    public static void commit(boolean malilibChanged) {
        Binds.commit();
        if (MALILIB != null && malilibChanged) {
            MALILIB.refresh();
            MALILIB.save();
        }
    }
}
