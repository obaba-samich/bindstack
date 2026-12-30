package io.github.obabasamich.bindstack.game;

import io.github.obabasamich.bindstack.core.Action;
import io.github.obabasamich.bindstack.core.Bind;

import java.util.List;

/** An action whose binds can be changed. Changes take effect with {@link Hotkeys#commit}. */
public interface GameAction extends Action {
    void setBinds(List<Bind> binds);

    void reset();

    /** Whether any keys can be held together, not just modifiers. */
    boolean takesChords();

    /** The binds as presets store them. */
    List<String> save();

    void load(List<String> binds);

    List<String> defaults();

    /** Where presets store the action. */
    default String presetId() {
        return id();
    }
}
