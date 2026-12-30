package io.github.obabasamich.bindstack.gui;

/** One page of the screen. */
interface Tab {
    /** Adds the widgets. Called again whenever the window size or the tab changes. */
    void init(int top, int bottom);

    /** The binds or options changed. */
    default void refresh() {
    }

    void draw(Gfx g, int mouseX, int mouseY);

    boolean clicked(double x, double y, int button);

    default boolean dragged(double y) {
        return false;
    }

    default void released() {
    }

    default boolean scrolled(double x, double y, double amount) {
        return false;
    }
}
