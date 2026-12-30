package io.github.obabasamich.bindstack.core;

/** When a bind is listened to. */
public enum Context {
    GAME, GUI, ANY, DEBUG;

    public boolean overlaps(Context other) {
        // Debug binds only work together with the debug key
        return this == other || (this == ANY || other == ANY) && this != DEBUG && other != DEBUG;
    }
}
