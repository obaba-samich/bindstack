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

    /** The bind as shown to the player, such as {@code Ctrl + G}. */
    String label(Bind bind);
}
