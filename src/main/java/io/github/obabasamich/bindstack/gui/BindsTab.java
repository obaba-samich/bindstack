package io.github.obabasamich.bindstack.gui;

import io.github.obabasamich.bindstack.core.Action;
import io.github.obabasamich.bindstack.core.Bind;
import io.github.obabasamich.bindstack.core.Search;
import io.github.obabasamich.bindstack.core.SortOrder;
import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.GameAction;
import io.github.obabasamich.bindstack.game.Keys;
import io.github.obabasamich.bindstack.game.Presets;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import static io.github.obabasamich.bindstack.gui.BindStackScreen.*;

/** The list of actions and their binds. */
final class BindsTab implements Tab {
    private enum Show {
        ALL, CONFLICTS, UNBOUND, CHANGED
    }

    private static final int CHIP = 16, RESET_WIDTH = 36, GAP = 3;
    // Groups the player folded, until the game closes
    private static final Set<String> FOLDED = new HashSet<>();

    /** A small button in a row: a bind, add, or reset. */
    private record Chip(int x, int y, int width, String label, int index) {
        static final int ADD = -1, RESET = -2;

        boolean contains(double mouseX, double mouseY) {
            return mouseX >= x && mouseX < x + width && mouseY >= y && mouseY < y + CHIP;
        }
    }

    /** An action, or a group title when there is no action. Positions count from the top of the list. */
    private record Row(String group, int count, GameAction action, int y, int height, List<Chip> chips) {
    }

    private final BindStackScreen screen;
    private final Scroll scroll = new Scroll();
    private String query = "";
    private Show show = Show.ALL;
    private List<Row> rows = List.of();
    private List<GameAction> shown = List.of();
    private Button reset;
    private boolean confirmReset;
    private int top, bottom;

    BindsTab(BindStackScreen screen) {
        this.screen = screen;
    }

    void search(String text) {
        query = text;
        show = Show.ALL;
        scroll.set(0);
    }

    private static Component option(String key, Enum<?> value) {
        return Component.translatable(key, Component.translatable(key + "." + value.name().toLowerCase(Locale.ROOT)));
    }

    @Override
    public void init(int top, int bottom) {
        this.top = top + 24;
        this.bottom = bottom;
        int right = screen.width - MARGIN;
        int button = Math.min(110, (screen.width - 2 * MARGIN) / 4);
        EditBox search = new EditBox(Minecraft.getInstance().font, MARGIN + 1, top + 1, right - MARGIN - 2 * button - 8, 18, Component.translatable("bindstack.search"));
        search.setMaxLength(200);
        search.setValue(query);
        search.setHint(Component.translatable("bindstack.search").withStyle(ChatFormatting.DARK_GRAY));
        search.setTooltip(net.minecraft.client.gui.components.Tooltip.create(Component.translatable("bindstack.search.help")));
        search.setResponder(text -> {
            if (!text.equals(query)) {
                query = text;
                scroll.set(0);
                screen.stopCapture();
                refresh();
            }
        });
        screen.add(search);
        screen.button(option("bindstack.show", show), right - 2 * button - 2, top, button, b -> {
            show = Show.values()[(show.ordinal() + 1) % Show.values().length];
            b.setMessage(option("bindstack.show", show));
            scroll.set(0);
            screen.stopCapture();
            refresh();
        });
        screen.button(option("bindstack.sort", Binds.settings().sort), right - button, top, button, b -> {
            Binds.settings().sort = Binds.settings().sort.next();
            Binds.saveSettings();
            b.setMessage(option("bindstack.sort", Binds.settings().sort));
            refresh();
        });
        confirmReset = false;
        reset = screen.button("bindstack.reset_all", MARGIN, screen.height - 24, 90, b -> resetShown());
        screen.filterCheckboxes(MARGIN + 98);
    }

    private void resetShown() {
        if (!confirmReset) {
            confirmReset = true;
            reset.setMessage(Component.translatable("bindstack.sure").withStyle(ChatFormatting.RED));
            return;
        }
        screen.files(() -> {
            Binds.PRESETS.backup(Presets.current(Binds.settings().preset));
            shown.forEach(GameAction::reset);
            screen.commit(shown.stream().anyMatch(GameAction::isMalilib));
            screen.say(GREEN, "bindstack.was_reset");
        });
    }

    @Override
    public void refresh() {
        Model model = screen.model;
        Search search = Search.parse(query);
        List<GameAction> list = new ArrayList<>();
        for (GameAction action : model.actions) {
            boolean conflict = model.conflicts.containsKey(action.id());
            boolean wanted = switch (show) {
                case ALL -> true;
                case CONFLICTS -> conflict;
                case UNBOUND -> model.binds(action).isEmpty();
                case CHANGED -> !action.isDefault();
            };
            if (wanted && search.matches(action, conflict)) {
                list.add(action);
            }
        }
        SortOrder sort = Binds.settings().sort;
        if (sort.comparator() != null) {
            list.sort(sort.comparator());
        }
        shown = list;
        // Groups keep the order in which they first appear
        rows = new ArrayList<>();
        java.util.Map<String, List<GameAction>> groups = new java.util.LinkedHashMap<>();
        for (GameAction action : list) {
            String group = switch (sort) {
                case CATEGORY -> action.category().equals(action.ownerName()) ? action.category() : action.ownerName() + ": " + action.category();
                case MOD -> action.ownerName();
                default -> "";
            };
            groups.computeIfAbsent(group, k -> new ArrayList<>()).add(action);
        }
        int y = 0;
        for (var group : groups.entrySet()) {
            if (!group.getKey().isEmpty()) {
                rows.add(new Row(group.getKey(), group.getValue().size(), null, y, 18, List.of()));
                y += 18;
                // A search looks into folded groups too
                if (FOLDED.contains(group.getKey()) && query.isBlank()) {
                    continue;
                }
            }
            for (GameAction action : group.getValue()) {
                Row row = layout(action, y);
                rows.add(row);
                y += row.height;
            }
        }
        scroll.layout(screen.width - MARGIN - Scroll.BAR, top, bottom - top, y);
        confirmReset = false;
        reset.setMessage(shown.size() == model.actions.size() ? Component.translatable("bindstack.reset_all") : Component.translatable("bindstack.reset_shown", shown.size()));
        reset.active = shown.stream().anyMatch(action -> !action.isDefault());
    }

    private int right() {
        return screen.width - MARGIN - Scroll.BAR - 4;
    }

    private int nameWidth() {
        return Math.max(100, (screen.width - 2 * MARGIN) * 2 / 5);
    }

    // Binds go from left to right after the name and wrap; add and reset stay at the right edge
    private Row layout(GameAction action, int y) {
        List<Chip> chips = new ArrayList<>();
        int left = MARGIN + nameWidth(), edge = right() - CHIP - RESET_WIDTH - 2 * GAP;
        int x = left, line = y + 2;
        List<String> labels = new ArrayList<>(screen.model.binds(action).stream().map(action::label).toList());
        Target target = screen.target();
        boolean here = target != null && target.action().id().equals(action.id());
        if (labels.isEmpty() || here && target.index() >= labels.size()) {
            labels.add(Component.translatable("bindstack.unbound").getString());
        }
        for (int i = 0; i < labels.size(); i++) {
            String label = labels.get(i);
            if (here && target.index() == i) {
                List<String> held = screen.captured().stream().map(Keys::name).toList();
                label = held.isEmpty() ? Component.translatable("bindstack.press").getString() : String.join(" + ", held) + " + ...";
            }
            int width = Math.min(edge - left, Math.max(48, Gfx.width(label) + 10));
            if (x > left && x + width > edge) {
                x = left;
                line += CHIP + GAP;
            }
            chips.add(new Chip(x, line, width, label, i));
            x += width + GAP;
        }
        chips.add(new Chip(right() - RESET_WIDTH - GAP - CHIP, y + 2, CHIP, "+", Chip.ADD));
        chips.add(new Chip(right() - RESET_WIDTH, y + 2, RESET_WIDTH, Component.translatable("controls.reset").getString(), Chip.RESET));
        return new Row("", 0, action, y, line - y + CHIP + 2, chips);
    }

    @Override
    public void draw(Gfx g, int mouseX, int mouseY) {
        if (screen.target() != null) {
            // The label follows the keys being held
            refresh();
        }
        g.fill(MARGIN, top, screen.width - 2 * MARGIN, bottom - top, 0x70000000);
        g.clip(MARGIN, top, screen.width - 2 * MARGIN, bottom - top);
        boolean inside = mouseY >= top && mouseY < bottom && mouseX >= MARGIN && mouseX < right();
        int offset = top - scroll.offset();
        for (Row row : rows) {
            int y = row.y + offset;
            if (y + row.height < top || y > bottom) {
                continue;
            }
            boolean hovered = inside && mouseY >= y && mouseY < y + row.height;
            if (row.action == null) {
                boolean folded = FOLDED.contains(row.group) && query.isBlank();
                g.fill(MARGIN, y + 1, right() - MARGIN, row.height - 2, hovered ? 0x60FFFFFF : 0x30FFFFFF);
                g.text((folded ? "+ " : "- ") + Gfx.fit(row.group, right() - MARGIN - 50), MARGIN + 5, y + 5, YELLOW);
                String count = String.valueOf(row.count);
                g.text(count, right() - 5 - Gfx.width(count), y + 5, GREY);
            } else {
                drawAction(g, row, y, hovered, mouseX, mouseY - offset);
            }
        }
        g.unclip();
        scroll.draw(g);
        if (rows.isEmpty()) {
            g.centered(Component.translatable("bindstack.nothing").getString(), screen.width / 2, (top + bottom) / 2 - 4, GREY);
        }
    }

    private void drawAction(Gfx g, Row row, int y, boolean hovered, int mouseX, int listY) {
        GameAction action = row.action;
        Model model = screen.model;
        if (hovered) {
            g.fill(MARGIN, y, right() - MARGIN, row.height, 0x20FFFFFF);
        }
        g.fill(MARGIN + 1, y + 3, 2, row.height - 6, model.color(action.owner()));
        g.text(Gfx.fit(action.name(), nameWidth() - 12), MARGIN + 7, y + 6, WHITE);
        if (hovered && mouseX < MARGIN + nameWidth()) {
            g.tooltip(List.of(Component.literal(action.name()), Component.literal(action.ownerName()).withStyle(ChatFormatting.BLUE),
                    Component.literal(action.id()).withStyle(ChatFormatting.DARK_GRAY)));
        }
        Target target = screen.target();
        List<Bind> binds = model.binds(action);
        for (Chip chip : row.chips) {
            boolean over = hovered && chip.contains(mouseX, listY);
            int chipY = chip.y - row.y + y;
            boolean capturing = target != null && target.action().id().equals(action.id()) && target.index() == chip.index;
            boolean bound = chip.index >= 0 && chip.index < binds.size();
            List<Action> clashes = bound ? model.conflicts(action, binds.get(chip.index)) : List.of();
            boolean enabled = chip.index != Chip.RESET || !action.isDefault();
            int border = capturing ? YELLOW : !clashes.isEmpty() ? RED : over && enabled ? WHITE : 0xFF606060;
            g.fill(chip.x, chipY, chip.width, CHIP, over && enabled ? 0xFF505050 : 0xFF303030);
            g.outline(chip.x, chipY, chip.width, CHIP, border);
            int color = capturing ? YELLOW : !enabled ? 0xFF606060 : chip.index < 0 || bound ? WHITE : GREY;
            g.centered(Gfx.fit(chip.label, chip.width - 4), chip.x + chip.width / 2, chipY + 4, color);
            if (over && !capturing) {
                g.tooltip(chipTooltip(chip, bound, clashes));
            }
        }
    }

    private static List<Component> chipTooltip(Chip chip, boolean bound, List<Action> clashes) {
        if (chip.index == Chip.ADD) {
            return List.of(Component.translatable("bindstack.add"));
        }
        if (chip.index == Chip.RESET) {
            return List.of();
        }
        List<Component> lines = new ArrayList<>();
        if (!clashes.isEmpty()) {
            lines.add(Component.translatable("bindstack.also_used").withStyle(ChatFormatting.RED));
            clashes.stream().limit(8).forEach(other -> lines.add(Component.literal(other.name() + " (" + other.ownerName() + ")")));
        }
        lines.add(Component.translatable(bound ? "bindstack.chip.help" : "bindstack.chip.set").withStyle(ChatFormatting.GRAY));
        return lines;
    }

    @Override
    public boolean clicked(double x, double y, int button) {
        if (scroll.clicked(x, y)) {
            return true;
        }
        if (y < top || y >= bottom || x < MARGIN || x >= right()) {
            return false;
        }
        double listY = y - top + scroll.offset();
        for (Row row : rows) {
            if (listY < row.y || listY >= row.y + row.height) {
                continue;
            }
            if (row.action == null) {
                if (query.isBlank() && !FOLDED.remove(row.group)) {
                    FOLDED.add(row.group);
                }
                refresh();
                return true;
            }
            for (Chip chip : row.chips) {
                if (chip.contains(x, listY)) {
                    chipClicked(row.action, chip, button);
                    return true;
                }
            }
        }
        return false;
    }

    private void chipClicked(GameAction action, Chip chip, int button) {
        List<Bind> binds = new ArrayList<>(screen.model.binds(action));
        if (chip.index == Chip.RESET) {
            if (!action.isDefault()) {
                action.reset();
                screen.commit(action.isMalilib());
            }
        } else if (button == RIGHT) {
            if (chip.index >= 0 && chip.index < binds.size()) {
                binds.remove(chip.index);
                action.setBinds(binds);
                screen.commit(action.isMalilib());
            }
        } else if (button == LEFT) {
            screen.startCapture(action, chip.index == Chip.ADD ? binds.size() : chip.index);
            refresh();
        }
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
        scroll.by(-amount * 30);
        return true;
    }
}
