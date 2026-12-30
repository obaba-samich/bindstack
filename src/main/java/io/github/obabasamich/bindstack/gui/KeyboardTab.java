package io.github.obabasamich.bindstack.gui;

import io.github.obabasamich.bindstack.core.Action;
import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.Context;
import io.github.obabasamich.bindstack.core.KeyboardLayout;
import io.github.obabasamich.bindstack.core.Modifiers;
import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.Keys;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static io.github.obabasamich.bindstack.gui.BindStackScreen.*;

/** A keyboard and mouse that show which mod uses each key, and which keys are free. */
final class KeyboardTab implements Tab {
    private static final int FREE = 0xFF2A2A2A;

    private record Use(Action action, Bind bind) {
    }

    /** What a key does: with exactly the chosen modifiers, and with anything else held. */
    private record Uses(List<Use> here, List<Use> elsewhere) {
        Uses() {
            this(new ArrayList<>(), new ArrayList<>());
        }
    }

    private final BindStackScreen screen;
    private final Set<String> held = new LinkedHashSet<>();
    private final Scroll scroll = new Scroll();
    private boolean debugLayer;
    // Only this mod's keys are lit
    private String onlyMod;
    private String selected;
    private Map<String, Uses> uses = Map.of();
    private Map<String, Integer> mods = Map.of();
    private int free;
    private int top, bottom, panelTop;
    private float unit, left;

    KeyboardTab(BindStackScreen screen) {
        this.screen = screen;
    }

    @Override
    public void init(int top, int bottom) {
        this.top = top + 26;
        this.bottom = bottom;
        int x = MARGIN;
        for (String modifier : List.of(Modifiers.CTRL, Modifiers.SHIFT, Modifiers.ALT)) {
            Button button = screen.button(Component.empty(), x, top, 52, b -> {
                if (!held.remove(modifier)) {
                    held.add(modifier);
                }
                debugLayer = false;
                screen.openTab(1);
            });
            button.setMessage(layerLabel(Keys.name(modifier), held.contains(modifier)));
            x += 54;
        }
        if (screen.model.hasDebug && Binds.settings().showDebug) {
            screen.button(layerLabel("F3", debugLayer), x, top, 52, b -> {
                debugLayer = !debugLayer;
                held.clear();
                screen.openTab(1);
            });
        } else {
            debugLayer = false;
        }
        screen.filterCheckboxes(MARGIN);
        // The panel below keeps room for a few lines
        float byWidth = (screen.width - 2 * MARGIN) / KeyboardLayout.WIDTH, byHeight = (bottom - this.top - 52) / KeyboardLayout.HEIGHT;
        unit = Math.max(8, Math.min(30, Math.min(byWidth, byHeight)));
        left = (screen.width - unit * KeyboardLayout.WIDTH) / 2;
        panelTop = this.top + Math.round(unit * KeyboardLayout.HEIGHT) + 4;
    }

    private static Component layerLabel(String name, boolean on) {
        return Component.literal(name).withStyle(on ? ChatFormatting.YELLOW : ChatFormatting.WHITE);
    }

    @Override
    public void refresh() {
        uses = new HashMap<>();
        Map<String, Integer> counts = new HashMap<>();
        for (Action action : screen.model.actions) {
            boolean debug = action.context() == Context.DEBUG;
            for (Bind raw : screen.model.binds(action)) {
                Bind bind = raw.normalized();
                Use use = new Use(action, raw);
                Uses key = uses.computeIfAbsent(bind.key(), k -> new Uses());
                boolean here = debug == debugLayer && Set.copyOf(bind.held()).equals(held);
                (here ? key.here : key.elsewhere).add(use);
                if (here) {
                    counts.merge(action.owner(), 1, Integer::sum);
                }
                // Keys other than modifiers that are held as part of a chord aren't free either
                for (String other : bind.held()) {
                    if (!Modifiers.ALL.contains(other)) {
                        uses.computeIfAbsent(other, k -> new Uses()).elsewhere.add(use);
                    }
                }
            }
        }
        mods = new LinkedHashMap<>();
        counts.entrySet().stream().sorted(Map.Entry.<String, Integer>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()))
                .forEach(entry -> mods.put(entry.getKey(), entry.getValue()));
        if (onlyMod != null && !mods.containsKey(onlyMod)) {
            onlyMod = null;
        }
        free = (int) KeyboardLayout.CAPS.stream().filter(cap -> isFree(Keys.local(cap.key()))).count();
        scroll.layout(screen.width / 2 - 4 - Scroll.BAR, panelTop + 14, bottom - panelTop - 14, mods.size() * 11);
    }

    private static boolean isFixed(String key) {
        //? if >=1.21.9 {
        return key.equals("key.keyboard.escape");
        //?} else
        /*return List.of("key.keyboard.escape", "key.keyboard.f1", "key.keyboard.f3", "key.keyboard.f4").contains(key);*/
    }

    private boolean isFree(String key) {
        return !isFixed(key) && (!uses.containsKey(key) || uses.get(key).here.isEmpty());
    }

    private boolean clash(List<Use> list) {
        return list.stream().anyMatch(use -> !screen.model.conflicts(use.action, use.bind).isEmpty());
    }

    @Override
    public void draw(Gfx g, int mouseX, int mouseY) {
        String hovered = null;
        for (KeyboardLayout.Cap cap : KeyboardLayout.CAPS) {
            String key = Keys.local(cap.key());
            // Edges are rounded, not sizes, so keys line up
            int x = Math.round(left + cap.x() * unit), y = Math.round(top + cap.y() * unit);
            int w = Math.round(left + (cap.x() + cap.w()) * unit) - x - 1, h = Math.round(top + (cap.y() + cap.h()) * unit) - y - 1;
            boolean over = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
            if (over) {
                hovered = key;
            }
            drawKey(g, key, x, y, w, h, over);
        }
        drawMods(g, mouseX, mouseY);
        drawDetails(g, hovered != null ? hovered : selected);
        if (hovered != null) {
            g.tooltip(tooltip(hovered));
        }
    }

    private void drawKey(Gfx g, String key, int x, int y, int w, int h, boolean over) {
        Uses use = uses.getOrDefault(key, new Uses());
        List<String> owners = use.here.stream().map(u -> u.action.owner()).distinct().filter(owner -> onlyMod == null || onlyMod.equals(owner)).toList();
        g.fill(x, y, w, h, isFixed(key) ? 0xFF555555 : FREE);
        for (int i = 0; i < owners.size(); i++) {
            int from = w * i / owners.size(), to = w * (i + 1) / owners.size();
            g.fill(x + from, y, to - from, h, screen.model.color(owners.get(i)));
        }
        boolean clash = clash(use.here);
        g.outline(x, y, w, h, over || key.equals(selected) ? WHITE : clash ? 0xFFFF3030 : owners.isEmpty() ? 0xFF454545 : 0x60000000);
        if (clash && w > 6) {
            g.outline(x + 1, y + 1, w - 2, h - 2, 0xFFFF3030);
        }
        g.shrunk(shortName(key), x + w / 2f, y + h / 2f, w - 4, owners.isEmpty() ? 0xFF909090 : WHITE);
        // A dot: the key does something together with other keys
        if (!use.elsewhere.isEmpty() && w > 8) {
            g.fill(x + w - 4, y + 2, 2, 2, YELLOW);
        }
    }

    private static String shortName(String key) {
        return switch (key) {
            case "key.mouse.left" -> "LMB";
            case "key.mouse.right" -> "RMB";
            case "key.mouse.middle" -> "MMB";
            case "key.mouse.4", "key.mouse.5", "key.mouse.6", "key.mouse.7", "key.mouse.8" -> "M" + key.charAt(key.length() - 1);
            case "key.keyboard.escape" -> "Esc";
            case "key.keyboard.backspace" -> "Back";
            case "key.keyboard.caps.lock" -> "Caps";
            case "key.keyboard.left.shift", "key.keyboard.right.shift" -> "Shift";
            case "key.keyboard.left.control", "key.keyboard.right.control" -> "Ctrl";
            case "key.keyboard.left.alt", "key.keyboard.right.alt" -> "Alt";
            case "key.keyboard.left.win", "key.keyboard.right.win" -> "Win";
            case "key.keyboard.menu", "key.keyboard.application" -> "Menu";
            case "key.keyboard.print.screen" -> "Prt";
            case "key.keyboard.scroll.lock" -> "Scr";
            case "key.keyboard.pause" -> "Pau";
            case "key.keyboard.insert" -> "Ins";
            case "key.keyboard.delete" -> "Del";
            case "key.keyboard.home" -> "Hom";
            case "key.keyboard.page.up" -> "PgU";
            case "key.keyboard.page.down" -> "PgD";
            case "key.keyboard.num.lock" -> "Num";
            case "key.keyboard.up" -> "\u2191";
            case "key.keyboard.down" -> "\u2193";
            case "key.keyboard.left" -> "\u2190";
            case "key.keyboard.right" -> "\u2192";
            case "key.keyboard.keypad.enter" -> "Ent";
            case "key.keyboard.keypad.add" -> "+";
            case "key.keyboard.keypad.subtract" -> "-";
            case "key.keyboard.keypad.multiply" -> "*";
            case "key.keyboard.keypad.divide" -> "/";
            case "key.keyboard.keypad.decimal", "key.keyboard.keypad.period" -> ".";
            default -> key.startsWith("key.keyboard.keypad.") ? key.substring(20) : Keys.name(key);
        };
    }

    private List<Component> tooltip(String key) {
        List<Component> lines = new ArrayList<>();
        lines.add(Component.literal(Keys.name(key)).withStyle(ChatFormatting.YELLOW));
        Uses use = uses.getOrDefault(key, new Uses());
        if (isFixed(key)) {
            lines.add(Component.translatable("bindstack.fixed").withStyle(ChatFormatting.GRAY));
        } else if (use.here.isEmpty()) {
            lines.add(Component.translatable("bindstack.free").withStyle(ChatFormatting.GREEN));
        }
        use.here.stream().limit(10).forEach(u -> lines.add(line(u, false)));
        if (use.here.size() > 10) {
            lines.add(Component.literal("+" + (use.here.size() - 10)).withStyle(ChatFormatting.GRAY));
        }
        use.elsewhere.stream().limit(6).forEach(u -> lines.add(line(u, true)));
        if (use.elsewhere.size() > 6) {
            lines.add(Component.literal("+" + (use.elsewhere.size() - 6)).withStyle(ChatFormatting.GRAY));
        }
        return lines;
    }

    private static Component line(Use use, boolean withKeys) {
        String keys = withKeys ? (use.action.context() == Context.DEBUG ? "F3 + " : "") + use.action.label(use.bind) + ": " : "";
        return Component.literal(keys).withStyle(ChatFormatting.GRAY)
                .append(Component.literal(use.action.name()).withStyle(ChatFormatting.WHITE))
                .append(Component.literal(" (" + use.action.ownerName() + ")").withStyle(ChatFormatting.BLUE));
    }

    private void drawMods(Gfx g, int mouseX, int mouseY) {
        int width = screen.width / 2 - 4 - MARGIN, listTop = panelTop + 14;
        g.text(Component.translatable("bindstack.free_count", free).getString(), MARGIN + 2, panelTop + 2, GREEN);
        g.clip(MARGIN, listTop, width, bottom - listTop);
        int y = listTop - scroll.offset();
        for (var entry : mods.entrySet()) {
            boolean over = mouseX >= MARGIN && mouseX < MARGIN + width - Scroll.BAR && mouseY >= Math.max(y, listTop) && mouseY < Math.min(y + 11, bottom);
            boolean lit = onlyMod == null || onlyMod.equals(entry.getKey());
            g.fill(MARGIN + 2, y + 1, 8, 8, screen.model.color(entry.getKey()));
            String name = io.github.obabasamich.bindstack.game.Owners.name(entry.getKey()) + " (" + entry.getValue() + ")";
            g.text(Gfx.fit(name, width - 24), MARGIN + 14, y + 1, over ? YELLOW : lit ? WHITE : 0xFF707070);
            y += 11;
        }
        g.unclip();
        scroll.draw(g);
    }

    private void drawDetails(Gfx g, String key) {
        int x = screen.width / 2 + 4, y = panelTop + 2, width = screen.width - MARGIN - x;
        if (key == null) {
            g.text(Gfx.fit(Component.translatable("bindstack.keyboard.help").getString(), width), x, y, GREY);
            return;
        }
        Uses use = uses.getOrDefault(key, new Uses());
        g.text(Keys.name(key), x, y, YELLOW);
        y += 12;
        for (Use u : use.here.stream().sorted(Comparator.comparing(u -> u.action.name())).toList()) {
            if (y + 9 > bottom) {
                break;
            }
            g.fill(x, y, 8, 8, screen.model.color(u.action.owner()));
            g.text(Gfx.fit(u.action.name(), width - 12), x + 12, y, WHITE);
            y += 11;
        }
    }

    @Override
    public boolean clicked(double x, double y, int button) {
        if (scroll.clicked(x, y)) {
            return true;
        }
        for (KeyboardLayout.Cap cap : KeyboardLayout.CAPS) {
            float capX = left + cap.x() * unit, capY = top + cap.y() * unit;
            if (x >= capX && x < capX + cap.w() * unit && y >= capY && y < capY + cap.h() * unit) {
                String key = Keys.local(cap.key());
                if (key.equals(selected) && uses.containsKey(key)) {
                    // A second click shows the key's binds in the list
                    screen.bindsTab.search("key:\"" + Keys.name(key) + "\"");
                    screen.openTab(0);
                } else {
                    selected = key;
                }
                return true;
            }
        }
        int listTop = panelTop + 14;
        if (y >= listTop && y < bottom && x >= MARGIN && x < screen.width / 2.0 - 4 - Scroll.BAR) {
            int index = (int) (y - listTop + scroll.offset()) / 11;
            if (index < mods.size()) {
                String mod = new ArrayList<>(mods.keySet()).get(index);
                onlyMod = mod.equals(onlyMod) ? null : mod;
                return true;
            }
        }
        selected = null;
        onlyMod = null;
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
        scroll.by(-amount * 22);
        return true;
    }
}
