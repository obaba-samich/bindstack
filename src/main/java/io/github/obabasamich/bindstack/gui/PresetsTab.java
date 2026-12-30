package io.github.obabasamich.bindstack.gui;

import io.github.obabasamich.bindstack.core.Settings;
import io.github.obabasamich.bindstack.core.ShareCode;
import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.Places;
import io.github.obabasamich.bindstack.game.Presets;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.util.List;
import java.util.Locale;

import static io.github.obabasamich.bindstack.gui.BindStackScreen.*;

/** Saving, loading and sharing presets, and which preset belongs to which server or world. */
final class PresetsTab implements Tab {
    private static final int LINE = 16;
    private final BindStackScreen screen;
    private final Scroll scroll = new Scroll();
    private List<String> names = List.of();
    private String selected = "";
    private String typed = "";
    private boolean confirmDelete;
    private int top, bottom, middle, placesTop;

    PresetsTab(BindStackScreen screen) {
        this.screen = screen;
        selected = Binds.settings().preset;
    }

    private void rebuild() {
        screen.openTab(2);
    }

    @Override
    public void init(int top, int bottom) {
        Settings settings = Binds.settings();
        Minecraft client = Minecraft.getInstance();
        this.top = top;
        middle = screen.width * 2 / 5;
        names = Presets.names();
        if (!names.contains(selected)) {
            selected = "";
        }

        // Left: the list, and a name to save the current binds under
        EditBox name = screen.add(new EditBox(client.font, MARGIN + 1, bottom - 21, middle - MARGIN - 66, 18, Component.translatable("bindstack.preset.name")));
        name.setMaxLength(60);
        name.setHint(Component.translatable("bindstack.preset.name").withStyle(ChatFormatting.DARK_GRAY));
        name.setValue(typed);
        Button save = screen.button("bindstack.preset.save_new", middle - 62, bottom - 22, 62, b -> screen.files(() -> {
            String wanted = typed.strip();
            Presets.save(wanted);
            selected = wanted;
            typed = "";
            screen.say(GREEN, "bindstack.saved", wanted);
            screen.refresh();
            rebuild();
        }));
        save.active = canUse(typed);
        name.setResponder(text -> {
            typed = text;
            save.active = canUse(text);
        });
        this.bottom = bottom - 26;
        scroll.layout(middle - Scroll.BAR, top, this.bottom - top, names.size() * LINE);

        // Right: what to do with the selected preset
        int x = middle + 8, width = (screen.width - MARGIN - x - 4) / 2, x2 = x + width + 4, y = top;
        boolean any = !selected.isEmpty();
        confirmDelete = false;
        screen.button("bindstack.preset.load", x, y, width, b -> screen.files(() -> {
            Presets.load(selected);
            screen.say(GREEN, "bindstack.loaded", selected);
            screen.refresh();
            rebuild();
        })).active = any;
        screen.button("bindstack.preset.overwrite", x2, y, width, b -> screen.files(() -> {
            Presets.save(selected);
            screen.say(GREEN, "bindstack.saved", selected);
            screen.refresh();
        })).active = any;
        y += 22;
        screen.button("bindstack.preset.rename", x, y, width, b -> {
            String wanted = typed.strip();
            if (!canUse(wanted)) {
                screen.say(YELLOW, "bindstack.preset.rename.help");
                return;
            }
            screen.files(() -> {
                Presets.rename(selected, wanted);
                selected = wanted;
                typed = "";
                screen.refresh();
                rebuild();
            });
        }).active = any;
        screen.button("bindstack.preset.delete", x2, y, width, b -> {
            if (!confirmDelete) {
                confirmDelete = true;
                b.setMessage(Component.translatable("bindstack.sure").withStyle(ChatFormatting.RED));
                return;
            }
            screen.files(() -> {
                Presets.delete(selected);
                screen.refresh();
                rebuild();
            });
        }).active = any;
        y += 22;
        screen.button("bindstack.preset.undo", x, y, width, b -> screen.files(() -> {
            if (Presets.undo()) {
                screen.say(GREEN, "bindstack.undone");
            }
            selected = Binds.settings().preset;
            screen.refresh();
            rebuild();
        })).active = Binds.PRESETS.hasBackup();
        screen.button("bindstack.preset.folder", x2, y, width, b -> screen.files(() -> {
            Files.createDirectories(Binds.PRESETS.folder());
            //? if >=26.3 {
            com.mojang.blaze3d.Blaze3D.openPath(Binds.PRESETS.folder());
            //?} else
            /*net.minecraft.util.Util.getPlatform().openPath(Binds.PRESETS.folder());*/
        }));
        y += 22;
        if (settings.sharing) {
            screen.button("bindstack.preset.copy", x, y, width, b -> screen.files(() -> {
                String code = Presets.exportCode(selected);
                client.keyboardHandler.setClipboard(code);
                screen.say(GREEN, "bindstack.copied", code.length());
            })).active = any;
            screen.button("bindstack.preset.paste", x2, y, width, b -> paste(client.keyboardHandler.getClipboard()));
            y += 22;
        }
        if (settings.autoSwitch) {
            String place = Places.current(client);
            boolean here = any && selected.equals(settings.places.get(place));
            screen.button(Component.translatable("bindstack.place.here", onOff(here)), x, y, width, b -> {
                if (here) {
                    settings.places.remove(place);
                } else {
                    settings.places.put(place, selected);
                }
                Binds.saveSettings();
                rebuild();
            }).active = any && !place.isEmpty();
            boolean fallback = any && selected.equals(settings.fallback);
            screen.button(Component.translatable("bindstack.place.fallback", onOff(fallback)), x2, y, width, b -> {
                settings.fallback = fallback ? "" : selected;
                Binds.saveSettings();
                rebuild();
            }).active = any;
            y += 22;
        }
        placesTop = y + 4;
        int box = screen.checkbox("bindstack.auto_switch", MARGIN, screen.height - 24, settings.autoSwitch, value -> {
            settings.autoSwitch = value;
            Binds.saveSettings();
            rebuild();
        });
        screen.checkbox("bindstack.sharing", box, screen.height - 24, settings.sharing, value -> {
            settings.sharing = value;
            Binds.saveSettings();
            rebuild();
        });
    }

    private static Component onOff(boolean on) {
        return Component.translatable(on ? "options.on" : "options.off");
    }

    private boolean canUse(String name) {
        return !name.isBlank() && !names.contains(name.strip());
    }

    private void paste(String clipboard) {
        try {
            selected = Presets.importCode(clipboard);
            screen.say(GREEN, "bindstack.imported", selected);
            rebuild();
        } catch (ShareCode.InvalidCode e) {
            screen.say(RED, "bindstack.bad_code");
        } catch (IOException | IllegalArgumentException e) {
            screen.say(RED, "bindstack.failed", String.valueOf(e.getMessage()));
        }
    }

    /** The places of the selected preset. */
    private List<String> places() {
        Settings settings = Binds.settings();
        return !settings.autoSwitch || selected.isEmpty() ? List.of()
                : settings.places.entrySet().stream().filter(entry -> entry.getValue().equals(selected)).map(java.util.Map.Entry::getKey).toList();
    }

    private static String placeName(String place) {
        int colon = place.indexOf(':');
        return Component.translatable("bindstack.place." + place.substring(0, Math.max(0, colon)).toLowerCase(Locale.ROOT), place.substring(colon + 1)).getString();
    }

    @Override
    public void draw(Gfx g, int mouseX, int mouseY) {
        g.fill(MARGIN, top, middle - MARGIN, bottom - top, 0x70000000);
        g.clip(MARGIN, top, middle - MARGIN, bottom - top);
        int y = top - scroll.offset();
        for (String name : names) {
            boolean over = mouseX >= MARGIN && mouseX < middle - Scroll.BAR && mouseY >= Math.max(top, y) && mouseY < Math.min(bottom, y + LINE);
            boolean active = name.equals(Binds.settings().preset);
            if (name.equals(selected) || over) {
                g.fill(MARGIN, y, middle - MARGIN, LINE, name.equals(selected) ? 0x60FFFFFF : 0x25FFFFFF);
            }
            String label = active && screen.model.presetModified ? name + " *" : name;
            g.text(Gfx.fit(label, middle - MARGIN - 20), MARGIN + 6, y + 4, active ? GREEN : WHITE);
            y += LINE;
        }
        g.unclip();
        scroll.draw(g);
        if (names.isEmpty()) {
            g.centered(Gfx.fit(Component.translatable("bindstack.preset.none").getString(), middle - MARGIN - 8), (MARGIN + middle) / 2, (top + bottom) / 2 - 4, GREY);
        }
        y = placesTop;
        for (String place : places()) {
            boolean over = overPlace(mouseX, mouseY, y);
            g.text(Gfx.fit("x  " + placeName(place), screen.width - MARGIN - middle - 8), middle + 8, y, over ? RED : GREY);
            if (over) {
                g.tooltip(List.of(Component.translatable("bindstack.place.remove")));
            }
            y += 12;
        }
    }

    private boolean overPlace(double x, double y, int lineY) {
        return x >= middle + 8 && x < screen.width - MARGIN && y >= lineY - 1 && y < lineY + 11 && lineY + 10 < screen.height - 26;
    }

    @Override
    public boolean clicked(double x, double y, int button) {
        if (scroll.clicked(x, y)) {
            return true;
        }
        if (x >= MARGIN && x < middle && y >= top && y < bottom) {
            int index = (int) (y - top + scroll.offset()) / LINE;
            selected = index < names.size() ? names.get(index) : "";
            rebuild();
            return true;
        }
        int line = placesTop;
        for (String place : places()) {
            if (overPlace(x, y, line)) {
                Binds.settings().places.remove(place);
                Binds.saveSettings();
                rebuild();
                return true;
            }
            line += 12;
        }
        return false;
    }

    @Override
    public boolean dragged(double y) {
        return scroll.dragged(y);
    }

    @Override
    public void released() {
        scroll.released();
    }

    @Override
    public boolean scrolled(double x, double y, double amount) {
        scroll.by(-amount * LINE);
        return true;
    }
}
