package io.github.obabasamich.bindstack.gui;

/** The position and scroll bar of a list. */
final class Scroll {
    static final int BAR = 6;
    private int x, y, height, content;
    private double offset;
    private boolean dragging;

    /** @param x left edge of the scroll bar */
    void layout(int x, int y, int height, int content) {
        this.x = x;
        this.y = y;
        this.height = height;
        this.content = content;
        set(offset);
    }

    int offset() {
        return (int) offset;
    }

    void set(double value) {
        offset = Math.max(0, Math.min(value, Math.max(0, content - height)));
    }

    void by(double amount) {
        set(offset + amount);
    }

    private int thumb() {
        return Math.max(12, height * height / Math.max(1, content));
    }

    void draw(Gfx g) {
        if (content > height) {
            g.fill(x, y, BAR, height, 0x80000000);
            g.fill(x, y + (int) (offset * (height - thumb()) / (content - height)), BAR, thumb(), dragging ? 0xFFFFFFFF : 0xFFA0A0A0);
        }
    }

    boolean clicked(double mouseX, double mouseY) {
        dragging = content > height && mouseX >= x && mouseX < x + BAR && mouseY >= y && mouseY < y + height;
        return dragged(mouseY);
    }

    boolean dragged(double mouseY) {
        if (dragging) {
            set((mouseY - y - thumb() / 2.0) * (content - height) / Math.max(1, height - thumb()));
        }
        return dragging;
    }

    void released() {
        dragging = false;
    }
}
