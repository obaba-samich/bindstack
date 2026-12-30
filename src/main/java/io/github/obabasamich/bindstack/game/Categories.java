package io.github.obabasamich.bindstack.game;

import net.minecraft.client.KeyMapping;
import net.minecraft.network.chat.Component;

/** Key mapping categories: text before 1.21.9, objects since. */
final class Categories {
    private Categories() {
    }

    static String key(KeyMapping mapping) {
        //? if >=1.21.9 {
        return mapping.getCategory().id().toLanguageKey("key.category");
        //?} else {
        /*return mapping.getCategory();
        *///?}
    }

    static String label(KeyMapping mapping) {
        return Component.translatable(key(mapping)).getString();
    }

    static boolean isDebug(KeyMapping mapping) {
        //? if >=1.21.11 {
        // The debug key itself works like any other key
        var debug = net.minecraft.client.Minecraft.getInstance().options;
        return mapping.getCategory() == KeyMapping.Category.DEBUG && mapping != debug.keyDebugOverlay && mapping != debug.keyDebugModifier;
        //?} else {
        /*return false;
        *///?}
    }
}
