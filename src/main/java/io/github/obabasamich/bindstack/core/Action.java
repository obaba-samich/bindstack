package io.github.obabasamich.bindstack.core;

import java.util.List;

/** Something that can be bound to keys: a Minecraft key mapping or a MaLiLib hotkey. */
public interface Action {
    String id();

    String name();

    String category();

    /** Mod id of the mod the action comes from. */
    String owner();

    String ownerName();

    Context context();

    List<Bind> binds();

    boolean isDefault();

    boolean isMalilib();

    /** Whether the action belongs to a mod whose binds can only be looked at, not changed here. */
    default boolean isViewOnly() {
        return false;
    }

    /** Whether its keys do something right now. */
    default boolean isListening() {
        return true;
    }

    /** The bind as shown to the player, such as {@code Ctrl + G}. */
    String label(Bind bind);
}
