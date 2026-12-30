package io.github.obabasamich.bindstack.gui;

import io.github.obabasamich.bindstack.BindStack;
import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.Capture;
import io.github.obabasamich.bindstack.core.Settings;
import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.GameAction;
import io.github.obabasamich.bindstack.game.Hotkeys;
import io.github.obabasamich.bindstack.game.Presets;
import io.github.obabasamich.bindstack.mixin.OptionsSubScreenAccessor;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Checkbox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Util;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The Key Binds screen: a list of binds, a visual keyboard and presets. */
public final class BindStackScreen extends BaseScreen {
    static final int MARGIN = 8;
    static final int YELLOW = 0xFFFFFF55, RED = 0xFFFF5555, GREEN = 0xFF55FF55, GREY = 0xFFA0A0A0, WHITE = 0xFFFFFFFF;
    // The tab stays open between visits
    private static int tabIndex;

    /** The bind being set: index past the end of the list adds one. */
    record Target(GameAction action, int index) {
    }

    final Model model = new Model();
    private final Screen parent;
    private final Map<String, Tab> tabs = new LinkedHashMap<>();
    final BindsTab bindsTab = new BindsTab(this);
    private Target target;
    private Capture capture;
    // The key that finished a bind; its repeats must not do anything until it is released
    private String finished;
    private String message = "";
    private int messageColor;
    private long messageUntil;

    public BindStackScreen(Screen parent) {
        super(Component.translatable("bindstack.title"));
        this.parent = parent;
        tabs.put("bindstack.tab.binds", bindsTab);
        tabs.put("bindstack.tab.keyboard", new KeyboardTab(this));
        tabs.put("bindstack.tab.presets", new PresetsTab(this));
    }

    /** Swaps Minecraft's Key Binds screen, or another mod's version of it, for this one. */
    public static Screen replace(Screen screen) {
        return screen instanceof KeyBindsScreen ? new BindStackScreen(((OptionsSubScreenAccessor) screen).bindstack$lastScreen()) : screen;
    }

    private Tab tab() {
        return new ArrayList<>(tabs.values()).get(tabIndex);
    }

    void openTab(int index) {
        stopCapture();
        tabIndex = index;
        rebuildWidgets();
    }

    @Override
    protected void init() {
        model.refresh();
        int x = MARGIN;
        int index = 0;
        for (String key : tabs.keySet()) {
            int i = index++;
            Button button = button(key, x, 6, 64, b -> openTab(i));
            button.active = i != tabIndex;
            x += 66;
        }
        button(CommonComponents.GUI_DONE, width - MARGIN - 70, height - 24, 70, b -> onClose());
        tab().init(30, height - 28);
        tab().refresh();
    }

    @Override
    protected void repositionElements() {
        rebuildWidgets();
    }

    <T extends AbstractWidget> T add(T widget) {
        return addRenderableWidget(widget);
    }

    Button button(String key, int x, int y, int width, Button.OnPress press) {
        return button(Component.translatable(key), x, y, width, press);
    }

    Button button(Component label, int x, int y, int width, Button.OnPress press) {
        return add(Button.builder(label, press).bounds(x, y, width, 20).build());
    }

    /** Returns the x after the checkbox. */
    int checkbox(String key, int x, int y, boolean selected, java.util.function.Consumer<Boolean> change) {
        Checkbox box = add(Checkbox.builder(Component.translatable(key), font).pos(x, y + 2).selected(selected).onValueChange((c, value) -> change.accept(value)).build());
        return x + box.getWidth() + 8;
    }

    /** The checkboxes that decide which actions are listed, at the bottom of a tab. Returns the x after them. */
    int filterCheckboxes(int x) {
        Settings settings = Binds.settings();
        if (Hotkeys.MALILIB != null) {
            x = checkbox("bindstack.show_malilib", x, height - 24, settings.showMalilib, value -> {
                settings.showMalilib = value;
                optionsChanged();
            });
        }
        if (model.hasDebug) {
            x = checkbox("bindstack.show_debug", x, height - 24, settings.showDebug, value -> {
                settings.showDebug = value;
                optionsChanged();
            });
        }
        return x;
    }

    private void optionsChanged() {
        Binds.saveSettings();
        stopCapture();
        refresh();
    }

    void refresh() {
        model.refresh();
        tab().refresh();
    }

    /** Applies changes made to actions. */
    void commit(boolean malilib) {
        Hotkeys.commit(malilib);
        refresh();
    }

    void say(int color, String key, Object... args) {
        message = Component.translatable(key, args).getString();
        messageColor = color;
        messageUntil = Util.getMillis() + 5000;
    }

    /** Something that can fail on the disk; the player gets to know. */
    interface FileTask {
        void run() throws IOException;
    }

    void files(FileTask task) {
        try {
            task.run();
        } catch (IOException | IllegalArgumentException e) {
            BindStack.LOGGER.error("Preset action failed", e);
            say(RED, "bindstack.failed", String.valueOf(e.getMessage()));
        }
    }

    // ---- setting a bind ----

    Target target() {
        return target;
    }

    /** The keys held so far while setting a bind. */
    List<String> captured() {
        return capture == null ? List.of() : capture.keys();
    }

    void startCapture(GameAction action, int index) {
        setFocused(null);
        target = new Target(action, index);
        capture = new Capture(action.takesChords());
    }

    void stopCapture() {
        target = null;
        capture = null;
    }

    /** Called for every key and mouse button before the game sees it. Returns whether to keep it from the game. */
    public static boolean capture(InputConstants.Key key, boolean down) {
        return current() instanceof BindStackScreen screen && screen.captureKey(key.getName(), down);
    }

    private boolean captureKey(String key, boolean down) {
        if (key.equals(finished)) {
            if (!down) {
                finished = null;
            }
            return down;
        }
        if (target == null) {
            return false;
        }
        if (down && key.equals("key.keyboard.escape")) {
            finished = key;
            // As in Minecraft, Escape unbinds; a bind that is just being added is dropped
            finish(null);
            return true;
        }
        Bind bind = down ? capture.press(key) : capture.release(key);
        if (bind != null) {
            if (down) {
                finished = key;
            }
            finish(bind);
        }
        return down;
    }

    private void finish(Bind bind) {
        Target done = target;
        stopCapture();
        List<Bind> binds = new ArrayList<>(done.action.binds());
        if (done.index < binds.size()) {
            if (bind == null) {
                binds.remove(done.index);
            } else {
                binds.set(done.index, bind);
            }
        } else if (bind != null) {
            binds.add(bind);
        } else {
            return;
        }
        done.action.setBinds(binds);
        commit(done.action.isMalilib());
    }

    // ---- the rest of the screen ----

    @Override
    void draw(Gfx g, int mouseX, int mouseY) {
        tab().draw(g, mouseX, mouseY);
        int left = MARGIN + 66 * tabs.size() + 6, room = width - MARGIN - left;
        String text;
        int color;
        if (Util.getMillis() < messageUntil) {
            text = message;
            color = messageColor;
        } else if (Binds.settings().preset.isEmpty()) {
            return;
        } else {
            text = Component.translatable(model.presetModified ? "bindstack.active_modified" : "bindstack.active", Binds.settings().preset).getString();
            color = GREY;
        }
        text = Gfx.fit(text, room);
        g.text(text, width - MARGIN - Gfx.width(text), 12, color);
    }

    @Override
    boolean clicked(double x, double y, int button) {
        return tab().clicked(x, y, button);
    }

    @Override
    boolean dragged(double y) {
        return tab().dragged(y);
    }

    @Override
    void released() {
        tab().released();
    }

    @Override
    boolean scrolled(double x, double y, double amount) {
        return tab().scrolled(x, y, amount);
    }

    /** Preset files dropped on the window. */
    @Override
    public void onFilesDrop(List<Path> paths) {
        if (!Binds.settings().sharing) {
            return;
        }
        files(() -> {
            for (Path path : paths) {
                say(GREEN, "bindstack.imported", Presets.add(io.github.obabasamich.bindstack.core.PresetStore.read(path)));
            }
        });
        openTab(2);
    }

    @Override
    public void onClose() {
        stopCapture();
        open(parent);
    }

    @Override
    public boolean isPauseScreen() {
        return true;
    }
}
