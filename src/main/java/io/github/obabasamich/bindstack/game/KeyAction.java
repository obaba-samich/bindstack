package io.github.obabasamich.bindstack.game;

import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.Context;
import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

import java.util.List;

/** A Minecraft or mod key mapping. */
public record KeyAction(KeyMapping mapping, String id, String name, String category, String owner, String ownerName, Context context) implements GameAction {
    public static KeyAction of(KeyMapping mapping) {
        String owner = Owners.of(mapping);
        return new KeyAction(mapping, mapping.getName(), Component.translatable(mapping.getName()).getString(), Categories.label(mapping), owner,
                Owners.name(owner), Categories.isDebug(mapping) ? Context.DEBUG : Context.GAME);
    }

    @Override
    public List<Bind> binds() {
        return Binds.of(mapping);
    }

    private List<Bind> defaultBinds() {
        return Bind.effective(mapping.getDefaultKey().getName(), null);
    }

    @Override
    public boolean isDefault() {
        return binds().equals(defaultBinds());
    }

    @Override
    public boolean isMalilib() {
        return false;
    }

    @Override
    public String label(Bind bind) {
        return Keys.label(bind);
    }

    @Override
    public void setBinds(List<Bind> binds) {
        Binds.set(mapping, binds.stream().map(Bind::normalized).toList());
    }

    @Override
    public void reset() {
        Binds.set(mapping, defaultBinds());
    }

    @Override
    public boolean takesChords() {
        return false;
    }

    @Override
    public List<String> save() {
        return binds().stream().map(Bind::toString).toList();
    }

    @Override
    public void load(List<String> binds) {
        Binds.set(mapping, binds.stream().map(Bind::parse).toList());
    }

    @Override
    public List<String> defaults() {
        return defaultBinds().stream().map(Bind::toString).toList();
    }
}
