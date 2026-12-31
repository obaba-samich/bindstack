package io.github.obabasamich.bindstack.core;

import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;

class ActionsTest {
    record Fake(String id, String name, String category, String owner, String ownerName, Context context, List<Bind> binds, boolean isDefault)
            implements Action {
        @Override
        public boolean isMalilib() {
            return owner.equals("litematica");
        }

        @Override
        public String label(Bind bind) {
            StringBuilder out = new StringBuilder();
            bind.held().forEach(h -> out.append(h).append(" + "));
            return out + bind.key().substring(bind.key().lastIndexOf('.') + 1);
        }
    }

    static Fake action(String id, String owner, Context context, boolean isDefault, Bind... binds) {
        return new Fake(id, id, "Category", owner, owner, context, List.of(binds), isDefault);
    }

    static final Bind G = Bind.of("key.keyboard.g"), CTRL_G = Bind.of("key.keyboard.g", "ctrl"), F = Bind.of("key.keyboard.f");

    static Set<String> clashes(Action... actions) {
        return Conflicts.of(List.of(actions)).keySet();
    }

    @Test
    void sameKeyClashesButACombiDoesNot() {
        assertEquals(Set.of("a", "b"), clashes(action("a", "x", Context.GAME, false, G), action("b", "y", Context.GAME, false, F, G)));
        assertEquals(Set.of(), clashes(action("a", "x", Context.GAME, false, G), action("b", "y", Context.GAME, false, CTRL_G)));
    }

    @Test
    void eitherSideOfAModifierClashes() {
        Bind left = new Bind(List.of("key.keyboard.left.control"), "key.keyboard.g");
        assertEquals(Set.of("a", "b"), clashes(action("a", "x", Context.GAME, false, CTRL_G), action("b", "y", Context.ANY, false, left)));
    }

    @Test
    void contextsThatNeverOverlapDoNotClash() {
        assertEquals(Set.of(), clashes(action("a", "x", Context.GAME, false, G), action("b", "x", Context.DEBUG, false, G)));
        assertEquals(Set.of(), clashes(action("a", "x", Context.GAME, false, G), action("b", "y", Context.GUI, false, G)));
        assertEquals(Set.of("a", "b"), clashes(action("a", "x", Context.ANY, false, G), action("b", "y", Context.GUI, false, G)));
        assertEquals(Set.of("a", "b"), clashes(action("a", "x", Context.DEBUG, false, G), action("b", "x", Context.DEBUG, false, G)));
    }

    @Test
    void untouchedDefaultsOfOneModAreIntended() {
        assertEquals(Set.of(), clashes(action("a", "x", Context.GAME, true, G), action("b", "x", Context.GAME, true, G)));
        assertEquals(Set.of("a", "b"), clashes(action("a", "x", Context.GAME, true, G), action("b", "y", Context.GAME, true, G)));
    }

    @Test
    void malilibModifiersAndMouseButtonsWorkAlongsideOtherBinds() {
        for (String key : List.of("key.keyboard.left.shift", "key.mouse.left")) {
            assertEquals(Set.of(), clashes(action("a", "litematica", Context.GAME, true, Bind.of(key)), action("b", "minecraft", Context.GAME, true, Bind.of(key))));
            assertEquals(Set.of("a", "b"), clashes(action("a", "litematica", Context.GAME, false, Bind.of(key)), action("b", "minecraft", Context.GAME, true, Bind.of(key))));
        }
        assertEquals(Set.of("a", "b"), clashes(action("a", "litematica", Context.GAME, true, G), action("b", "minecraft", Context.GAME, true, G)));
    }

    record Shown(Fake action, boolean isListening) implements Action {
        public String id() { return action.id(); }
        public String name() { return action.name(); }
        public String category() { return action.category(); }
        public String owner() { return action.owner(); }
        public String ownerName() { return action.ownerName(); }
        public Context context() { return action.context(); }
        public List<Bind> binds() { return action.binds(); }
        public boolean isDefault() { return action.isDefault(); }
        public boolean isMalilib() { return false; }
        public boolean isViewOnly() { return true; }
        public String label(Bind bind) { return action.label(bind); }
    }

    @Test
    void viewOnlyBindsClashWhileTheyDoSomething() {
        Fake jump = action("jump", "minecraft", Context.GAME, true, G), module = action("module", "meteor-client", Context.GAME, false, G);
        assertEquals(Set.of("jump", "module"), clashes(jump, new Shown(module, true)));
        assertEquals(Set.of(), clashes(jump, new Shown(module, false)));
        // Meteor's own default modifiers are helpers, like MaLiLib's
        Bind alt = Bind.of("key.keyboard.left.alt");
        assertEquals(Set.of(), clashes(action("a", "x", Context.GAME, true, alt), new Shown(action("b", "meteor-client", Context.GAME, true, alt), true)));
    }

    private static List<String> search(String query, Action... actions) {
        List<Action> all = List.of(actions);
        var conflicts = Conflicts.of(all);
        List<String> out = new ArrayList<>();
        for (Action a : all) {
            if (Search.parse(query).matches(a, conflicts.containsKey(a.id()))) out.add(a.id());
        }
        return out;
    }

    @Test
    void searchFindsNamesModsAndKeys() {
        Fake open = new Fake("open", "Open Menu", "Hotkeys", "litematica", "Litematica", Context.GAME, List.of(CTRL_G), false);
        Fake jump = new Fake("jump", "Jump", "Movement", "minecraft", "Minecraft", Context.GAME, List.of(Bind.of("key.keyboard.space")), true);
        Fake none = new Fake("none", "Nothing Here", "Misc", "minecraft", "Minecraft", Context.GAME, List.of(), true);
        assertEquals(List.of("open"), search("OPEN", open, jump, none));
        assertEquals(List.of("open"), search("lite menu", open, jump, none));
        assertEquals(List.of("jump", "none"), search("mod:minecraft", open, jump, none));
        assertEquals(List.of("jump"), search("mod:minecraft cat:move", open, jump, none));
        assertEquals(List.of("open"), search("key:g", open, jump, none));
        assertEquals(List.of("open"), search("key:ctrl+g", open, jump, none));
        assertEquals(List.of(), search("key:s", open, jump, none));
        assertEquals(List.of("jump"), search("key:spa", open, jump, none));
        assertEquals(List.of("none"), search("is:unbound", open, jump, none));
        assertEquals(List.of("open"), search("is:changed", open, jump, none));
        assertEquals(List.of("none"), search("\"nothing here\"", open, jump, none));
        assertEquals(List.of("open", "jump", "none"), search("   ", open, jump, none));
        assertEquals(List.of(), search("weird:thing", open, jump, none));
        assertEquals(List.of("open", "jump", "none"), search("key:", open, jump, none));
    }

    @Test
    void sortsByNameAndKey() {
        Fake b = action("b", "x", Context.GAME, true, F), a = action("a", "y", Context.GAME, true, G), c = action("c", "x", Context.GAME, true);
        List<Fake> list = new ArrayList<>(List.of(b, a, c));
        list.sort(SortOrder.NAME.comparator());
        assertEquals(List.of(a, b, c), list);
        list.sort(SortOrder.NAME_REVERSED.comparator());
        assertEquals(List.of(c, b, a), list);
        // Unbound actions go last
        list.sort(SortOrder.KEY.comparator());
        assertEquals(List.of(b, a, c), list);
    }

    @Test
    void groupsByModAndCategory() {
        Fake jump = new Fake("jump", "Jump", "Movement", "minecraft", "Minecraft", Context.GAME, List.of(), true);
        Fake drop = new Fake("drop", "Drop", "Inventory", "minecraft", "Minecraft", Context.GAME, List.of(), true);
        Fake back = new Fake("back", "back", "Movement", "minecraft", "Minecraft", Context.GAME, List.of(), true);
        Fake zoom = new Fake("zoom", "Zoom", "Misc", "zoom", "zoom", Context.GAME, List.of(), true);
        Fake lite = new Fake("lite", "Menu", "Generic", "litematica", "Litematica", Context.GAME, List.of(), true);
        var mods = Groups.of(List.of(zoom, jump, lite, drop, back));
        assertEquals(List.of("Minecraft", "Litematica", "zoom"), mods.stream().map(Groups.Mod::name).toList());
        assertEquals(List.of("Movement", "Inventory"), List.copyOf(mods.getFirst().categories().keySet()));
        assertEquals(List.of(back, jump), mods.getFirst().categories().get("Movement"));
        assertEquals(3, mods.getFirst().size());
    }

    @Test
    void oldSortSettingFallsBackToMods() {
        assertNull(SortOrder.MOD.comparator());
        assertEquals(SortOrder.MOD, new Settings().sort);
        assertNull(new com.google.gson.Gson().fromJson("\"CATEGORY\"", SortOrder.class));
    }
}
