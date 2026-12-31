package io.github.obabasamich.bindstack.selftest;

import io.github.obabasamich.bindstack.BindStack;
import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.GameAction;
import io.github.obabasamich.bindstack.game.Hotkeys;
import io.github.obabasamich.bindstack.game.KeyAction;
import io.github.obabasamich.bindstack.game.Keys;
import io.github.obabasamich.bindstack.game.Presets;
import io.github.obabasamich.bindstack.gui.BindStackScreen;
import io.github.obabasamich.bindstack.mixin.InputInvokers;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.TitleScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.options.controls.KeyBindsScreen;
import net.minecraft.client.gui.screens.worldselection.CreateWorldScreen;
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
//?}

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.Optional;
import java.util.function.BooleanSupplier;
import java.util.stream.Stream;

/**
 * Tries the mod out in the real game: presses keys the way the window does, checks what they trigger, clicks through
 * the screen and takes pictures of it. Started with {@code -Dbindstack.selftest=true}; writes PASS or FAIL to
 * {@code bindstack-selftest.txt} and quits. Changes binds and creates a world, so never use a real game folder.
 */
public final class SelfTest {
    public static final boolean ENABLED = Boolean.getBoolean("bindstack.selftest");
    private static final int TIMEOUT = 400;
    private static final String G = "key.keyboard.g", H = "key.keyboard.h", CTRL = "key.keyboard.left.control";
    private static final List<Step> STEPS = new ArrayList<>();
    private static Minecraft client;
    private static int index, waited, pause;
    private static boolean done;
    private static String code;

    private record Step(String name, BooleanSupplier run) {
    }

    private SelfTest() {
    }

    /** Runs every tick until it returns true. */
    private static void until(String name, BooleanSupplier run) {
        STEPS.add(new Step(name, run));
    }

    private interface Test {
        void run() throws Exception;
    }

    private static void test(String name, Test run) {
        until(name, () -> {
            try {
                run.run();
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
            return true;
        });
    }

    private static void check(boolean ok, String what) {
        if (!ok) {
            throw new AssertionError(what);
        }
    }

    public static void tick(Minecraft minecraft) {
        if (done || pause-- > 0) {
            return;
        }
        client = minecraft;
        if (STEPS.isEmpty()) {
            steps();
        }
        Step step = STEPS.get(index);
        try {
            if (step.run.getAsBoolean()) {
                BindStack.LOGGER.info("Self-test: {} ok", step.name);
                index++;
                waited = 0;
                pause = 2;
                if (index == STEPS.size()) {
                    finish("PASS (" + STEPS.size() + " steps)");
                }
            } else if (++waited > TIMEOUT) {
                finish("FAIL: timed out: " + step.name + " on " + screen());
            }
        } catch (Throwable e) {
            BindStack.LOGGER.error("Self-test failed", e);
            finish("FAIL: " + step.name + ": " + e);
        }
    }

    private static void finish(String result) {
        done = true;
        try {
            Files.writeString(client.gameDirectory.toPath().resolve("bindstack-selftest.txt"), result + "\n");
        } catch (Exception e) {
            BindStack.LOGGER.error("Can't write the result", e);
        }
        client.stop();
    }

    // ---- input ----

    private static Screen screen() {
        return BindStackScreen.current();
    }

    private static boolean loading() {
        //? if >=26.2 {
        return client.gui.overlay() != null;
        //?} else
        /*return client.getOverlay() != null;*/
    }

    private static void show(Screen screen) {
        //? if >=26.2 {
        client.gui.setScreen(screen);
        //?} else
        /*client.setScreen(screen);*/
    }

    private static void key(String name, int action, int modifiers) {
        InputConstants.Key key = Keys.get(name);
        InputInvokers keyboard = (InputInvokers) client.keyboardHandler;
        //? if >=1.21.9 {
        KeyEvent event = new KeyEvent(key.getValue(), 0, modifiers/*? if >=26.4 {*//*, false*//*?}*/);
        //? if >=26.3 {
        // MaLiLib notes held keys from the raw SDL event, which comes before this
        if (Hotkeys.MALILIB != null) {
            MalilibKeys.raw(event, action);
        }
        //?}
        keyboard.bindstack$keyPress(client.getWindow().handle(), action, event);
        //?} else
        /*keyboard.bindstack$keyPress(client.getWindow().getWindow(), key.getValue(), 0, action, modifiers);*/
    }

    //? if >=26.3 {
    private static final class MalilibKeys {
        static void raw(KeyEvent event, int action) {
            fi.dy.masa.malilib.hotkeys.KeybindMulti.onKeyInputPre(event, action);
        }
    }
    //?}

    private static void press(String name) {
        key(name, InputConstants.PRESS, 0);
    }

    private static void release(String name) {
        key(name, InputConstants.RELEASE, 0);
    }

    private static final int CTRL_BIT = /*? if >=26.3 {*/ 64 /*?} else {*/ /*2 *//*?}*/;

    private static void click(double x, double y, int button) {
        // The click may close it
        Screen screen = screen();
        //? if >=1.21.9 {
        MouseButtonEvent event = new MouseButtonEvent(x, y, new MouseButtonInfo(button, 0));
        screen.mouseClicked(event, false);
        screen.mouseReleased(event);
        //?} else {
        /*screen.mouseClicked(x, y, button);
        screen.mouseReleased(x, y, button);
        *///?}
    }

    private static boolean isVisible(AbstractWidget widget) {
        //? if >=26.4 {
        /*return widget.isVisible();
        *///?} else {
        return widget.visible;
        //?}
    }

    private static void clickButton(String text) {
        for (GuiEventListener child : screen().children()) {
            if (child instanceof AbstractWidget widget && isVisible(widget) && widget.getMessage().getString().equals(text)) {
                check(widget.active, text + " is greyed out");
                click(widget.getX() + widget.getWidth() / 2.0, widget.getY() + widget.getHeight() / 2.0, InputConstants.MOUSE_BUTTON_LEFT);
                return;
            }
        }
        throw new AssertionError("no button " + text);
    }

    private static void picture(String name) {
        //? if >=1.21.6 {
        until("wait to draw " + name, () -> ++waited > 5);
        //?}
        test("picture " + name, () -> {
            Path folder = client.gameDirectory.toPath().resolve("screenshots");
            Files.createDirectories(folder);
            //? if >=26.2 {
            Screenshot.grab(client.gameDirectory, name + ".png", client.gameRenderer.mainRenderTarget(), 1, message -> { });
            //?} elif >=1.21.6 {
            /*Screenshot.grab(client.gameDirectory, name + ".png", client.getMainRenderTarget(), 1, message -> { });
            *///?} else
            /*Screenshot.grab(client.gameDirectory, name + ".png", client.getMainRenderTarget(), message -> { });*/
        });
    }

    private static GameAction action(String id) {
        return Hotkeys.all().stream().filter(action -> action.id().equals(id)).findFirst().orElseThrow(() -> new AssertionError("no action " + id));
    }

    private static List<String> binds(KeyMapping mapping) {
        return Binds.of(mapping).stream().map(Bind::toString).toList();
    }

    private static int clicks(KeyMapping mapping) {
        int count = 0;
        while (mapping.consumeClick()) {
            count++;
        }
        return count;
    }

    private static void bind(KeyMapping mapping, String... binds) {
        KeyAction.of(mapping).load(List.of(binds));
        Hotkeys.commit(false);
    }

    // ---- the test ----

    private static void steps() {
        var options = client.options;
        until("title screen", () -> {
            // Other mods can greet you with a screen of their own on the first start
            if (waited > 60 && !loading() && screen() != null && !(screen() instanceof TitleScreen)) {
                show(new TitleScreen());
            }
            return screen() instanceof TitleScreen && !loading();
        });
        test("the Key Binds screen is replaced", () -> {
            show(new KeyBindsScreen(screen(), options));
            check(screen() instanceof BindStackScreen, "got " + screen());
        });
        picture("1-binds");
        test("search for jump", () -> screen().children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.EditBox)
                .map(c -> (net.minecraft.client.gui.components.EditBox) c).findFirst().orElseThrow().setValue("key:space mod:minecraft"));
        picture("2-search");
        test("the + button adds a bind", () -> {
            // The only row left: + is the second button from the right
            click(screen().width - 8 - 6 - 4 - 36 - 3 - 8, 54 + 18 + 15 + 10, InputConstants.MOUSE_BUTTON_LEFT);
            press(CTRL);
        });
        picture("3-capture");
        test("a combo is captured", () -> {
            key(G, InputConstants.PRESS, CTRL_BIT);
            release(G);
            release(CTRL);
            check(binds(options.keyJump).equals(List.of("key.keyboard.space", "ctrl+key.keyboard.g")), "jump is " + binds(options.keyJump));
        });
        picture("4-combo");
        test("Escape drops an added bind and keeps the screen open", () -> {
            click(screen().width - 8 - 6 - 4 - 36 - 3 - 8, 54 + 18 + 15 + 10, InputConstants.MOUSE_BUTTON_LEFT);
            press("key.keyboard.escape");
            release("key.keyboard.escape");
            check(screen() instanceof BindStackScreen, "the screen closed");
            check(binds(options.keyJump).size() == 2, "jump is " + binds(options.keyJump));
        });
        test("list the owners", () -> Hotkeys.all().stream().filter(a -> !a.isMalilib() && !a.owner().equals("minecraft"))
                .forEach(a -> BindStack.LOGGER.info("Owner: {} / {} / {} / {} = {}", a.owner(), a.category(), a.name(), a.id(), a.save())));
        test("vanilla binds belong to Minecraft", () -> {
            for (KeyMapping mapping : List.of(options.keyJump, options.keyInventory, options.keyHotbarSlots[3], options.keyScreenshot)) {
                check(KeyAction.of(mapping).owner().equals("minecraft"), mapping.getName() + " belongs to " + KeyAction.of(mapping).owner());
            }
            check(action("key.bindstack.open").owner().equals("bindstack"), "own bind");
        });
        test("keyboard tab", () -> clickButton("Keyboard"));
        picture("5-keyboard");
        test("Ctrl layer", () -> clickButton("Ctrl"));
        picture("6-keyboard-ctrl");
        test("presets tab", () -> {
            clickButton("Ctrl");
            clickButton("Presets");
        });
        test("save, change, load and undo a preset", () -> {
            Presets.save("Jumpy");
            check(!Presets.isModified(), "changed right after saving");
            bind(options.keyJump, H);
            check(Presets.isModified(), "a change isn't noticed");
            Presets.load("Jumpy");
            check(binds(options.keyJump).size() == 2, "loaded jump is " + binds(options.keyJump));
            check(Presets.undo(), "nothing to undo");
            check(binds(options.keyJump).equals(List.of(H)), "undone jump is " + binds(options.keyJump));
            Presets.load("Jumpy");
        });
        test("share a preset", () -> {
            code = Presets.exportCode("Jumpy");
            BindStack.LOGGER.info("Share code with {} characters for {} actions: {}", code.length(), Hotkeys.all().size(), code);
            String name = Presets.importCode(code);
            check(name.equals("Jumpy 2"), "imported as " + name);
            check(Binds.PRESETS.load(name).withName("Jumpy").equals(Binds.PRESETS.load("Jumpy")), "the code changed the preset");
            Binds.settings().autoSwitch = true;
            Binds.settings().places.put("world:New World", "Jumpy");
            bind(options.keyJump, H);
        });
        test("reopen presets", () -> {
            show(new BindStackScreen(null));
        });
        picture("7-presets");
        test("make a world", () -> {
            //? if >=1.21.9 {
            CreateWorldScreen.openFresh(client, () -> { });
            //?} else
            /*CreateWorldScreen.openFresh(client, null);*/
        });
        until("world options", () -> screen() instanceof CreateWorldScreen);
        test("create it", () -> clickButton("Create New World"));
        until("in the world", () -> client.player != null && client.level != null && screen() == null && client.player.tickCount > 40);
        test("joining loaded the world's preset", () -> check(binds(options.keyJump).size() == 2, "jump is " + binds(options.keyJump)));
        test("any bind triggers, and the action ends with the last key", () -> {
            bind(options.keyJump, "key.keyboard.space", G);
            press(G);
            check(options.keyJump.isDown(), "G doesn't jump");
            press("key.keyboard.space");
            release(G);
            check(options.keyJump.isDown(), "stopped while Space is down");
            release("key.keyboard.space");
            check(!options.keyJump.isDown(), "still jumping");
        });
        test("a combo needs its modifier and wins over the plain key", () -> {
            bind(options.keyDrop, "ctrl+" + G);
            clicks(options.keyDrop);
            press(G);
            check(clicks(options.keyDrop) == 0 && options.keyJump.isDown(), "plain G");
            release(G);
            press(CTRL);
            key(G, InputConstants.PRESS, CTRL_BIT);
            check(clicks(options.keyDrop) == 1 && !options.keyJump.isDown(), "Ctrl + G");
            release(CTRL);
            check(options.keyDrop.isDown(), "letting go of Ctrl first ended the combo");
            release(G);
            check(!options.keyDrop.isDown(), "the combo is stuck");
        });
        test("keys without anything special still go through Minecraft", () -> {
            press("key.keyboard.w");
            check(options.keyUp.isDown(), "W");
            release("key.keyboard.w");
            check(!options.keyUp.isDown(), "W is stuck");
        });
        test("a held key doesn't get stuck behind a screen", () -> {
            press(G);
            show(new InventoryScreen(client.player));
            check(!options.keyJump.isDown(), "jumping in the inventory");
        });
        test("close the inventory with its extra bind", () -> {
            release(G);
            bind(options.keyInventory, "key.keyboard.e", "ctrl+" + H);
            press(H);
            release(H);
            check(screen() != null, "plain H closed it");
            key(H, InputConstants.PRESS, CTRL_BIT);
            release(H);
        });
        until("inventory closed", () -> screen() == null);
        test("nothing is held", () -> check(!options.keyJump.isDown() && !options.keyDrop.isDown(), "something is stuck"));
        if (malilibMenu().isPresent()) {
            malilib();
        }
        if (FabricLoader.getInstance().isModLoaded("meteor-client")) {
            meteor();
        }
        test("clashes", () -> {
            Binds.settings().showDebug = true;
            Presets.load("Jumpy");
            bind(options.keySwapOffhand, "key.keyboard.w", "shift+key.mouse.4");
            show(new BindStackScreen(null));
            clickButton("Binds");
            clickButton("Show: All");
        });
        picture("8-conflicts");

        test("keyboard with debug keys", () -> clickButton("Keyboard"));
        picture("9-keyboard-all");
        test("the screen closes", () -> clickButton("Done"));
        until("closed", () -> screen() == null);
    }

    private static void search(String text) {
        screen().children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.EditBox)
                .map(c -> (net.minecraft.client.gui.components.EditBox) c).findFirst().orElseThrow().setValue(text);
    }

    private static void openBinds() {
        show(new BindStackScreen(null));
        // Greyed out when that tab is still open from last time
        screen().children().stream().filter(c -> c instanceof Button b && b.active && b.getMessage().getString().equals("Binds")).findFirst()
                .ifPresent(b -> clickButton("Binds"));
    }

    private static void meteorBind(String module, String key, int modifiers) throws ReflectiveOperationException {
        Class<?> modules = Class.forName("meteordevelopment.meteorclient.systems.modules.Modules");
        Object found = modules.getMethod("get", String.class).invoke(modules.getMethod("get").invoke(null), module);
        Object keybind = found.getClass().getField("keybind").get(found);
        keybind.getClass().getMethod("set", boolean.class, int.class, int.class).invoke(keybind, true, Keys.get(key).getValue(), modifiers);
    }

    private static List<String> meteorBinds(String module) {
        return Hotkeys.viewOnly().stream().filter(a -> a.id().equals("meteor:" + module)).flatMap(a -> a.binds().stream()).map(Bind::toString).toList();
    }

    private static void meteor() {
        test("Meteor's keybinds are listed", () -> {
            check(meteorBinds("kill-aura").isEmpty(), "a module without a key is listed");
            meteorBind("kill-aura", "key.keyboard.k", CTRL_BIT);
            meteorBind("flight", "key.keyboard.space", 0);
            check(meteorBinds("kill-aura").equals(List.of("ctrl+key.keyboard.k")), "kill aura is " + meteorBinds("kill-aura"));
            check(meteorBinds("flight").equals(List.of("key.keyboard.space")), "flight is " + meteorBinds("flight"));
            Hotkeys.viewOnly().forEach(a -> BindStack.LOGGER.info("Meteor: {} / {} / {} = {}", a.owner(), a.category(), a.name(), a.binds()));
            check(!io.github.obabasamich.bindstack.compat.MeteorCompat.warned, "some keybinds can't be read");
            check(Hotkeys.viewOnly().stream().map(a -> a.id()).distinct().count() == Hotkeys.viewOnly().size(), "two binds share an id");
            check(Hotkeys.viewOnly().stream().allMatch(a -> a.binds().stream().noneMatch(b -> b.key().endsWith("-1"))), "a key that isn't one");
            check(Hotkeys.all().stream().noneMatch(a -> a.id().startsWith("meteor:")), "presets would save them");
        });
        test("search for them", () -> {
            openBinds();
            search("mod:meteor flight");
        });
        test("clicking one changes nothing", () -> {
            int name = Math.max(100, (screen().width - 16) * 2 / 5);
            click(8 + name + 10, 54 + 18 + 15 + 10, InputConstants.MOUSE_BUTTON_LEFT);
            press(H);
            release(H);
            click(8 + name + 10, 54 + 18 + 15 + 10, InputConstants.MOUSE_BUTTON_RIGHT);
            check(meteorBinds("flight").equals(List.of("key.keyboard.space")), "flight is " + meteorBinds("flight"));
            search("mod:meteor");
        });
        picture("m1-meteor");
        test("the space bar clashes with jumping", () -> {
            bind(client.options.keyJump, "key.keyboard.space");
            openBinds();
            search("key:space is:conflict");
        });
        picture("m2-meteor-clash");
        test("on the keyboard", () -> clickButton("Keyboard"));
        picture("m3-meteor-keyboard");
        test("done with Meteor", () -> show(null));
    }

    /** Litematica's menu if it is there, since its hotkey only answers to its own keybind object, or MaLiLib's. */
    private static Optional<GameAction> malilibMenu() {
        return Stream.of("openguimainmenu", "openguiconfigs")
                .flatMap(name -> Hotkeys.all().stream().filter(a -> a.isMalilib() && a.id().toLowerCase(Locale.ROOT).contains(name))).findFirst();
    }

    private static void malilib() {
        String[] opened = {null};
        test("an extra bind opens a MaLiLib menu", () -> {
            GameAction menu = malilibMenu().orElseThrow();
            opened[0] = menu.id();
            List<Bind> binds = new ArrayList<>(menu.binds());
            check(!binds.isEmpty(), "no default bind on " + menu.id());
            binds.add(new Bind(List.of("key.keyboard.b"), "key.keyboard.n"));
            menu.setBinds(binds);
            Hotkeys.commit(true);
            check(action(menu.id()).binds().equals(binds), "binds are " + action(menu.id()).binds());
            press("key.keyboard.b");
            press("key.keyboard.n");
            // Litematica opens its menu when the key is let go
            release("key.keyboard.n");
        });
        until("the menu of the MaLiLib mod", () -> screen() != null && screen().getClass().getName().startsWith("fi.dy.masa."));
        test("rebind a MaLiLib hotkey for real", () -> {
            release("key.keyboard.b");
            show(null);
            GameAction menu = action(opened[0]);
            menu.setBinds(List.of(new Bind(List.of(CTRL), "key.keyboard.k")));
            Hotkeys.commit(true);
            check(Objects.equals(menu.save(), List.of("LEFT_CONTROL,K")), "saved as " + menu.save());
            press(CTRL);
            key("key.keyboard.k", InputConstants.PRESS, CTRL_BIT);
            key("key.keyboard.k", InputConstants.RELEASE, CTRL_BIT);
        });
        until("the menu again", () -> screen() != null && screen().getClass().getName().startsWith("fi.dy.masa."));
        test("back to the game", () -> {
            release(CTRL);
            openBinds();
            search("is:malilib");
        });
        picture("m0-malilib");
        test("close the list", () -> show(null));
    }
}
