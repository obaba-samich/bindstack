package io.github.obabasamich.bindstack;

import io.github.obabasamich.bindstack.game.Binds;
import io.github.obabasamich.bindstack.game.Places;
import io.github.obabasamich.bindstack.gui.BindStackScreen;
import io.github.obabasamich.bindstack.selftest.SelfTest;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientLifecycleEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public final class BindStack implements ClientModInitializer {
    public static final String ID = "bindstack";
    public static final Logger LOGGER = LoggerFactory.getLogger("BindStack");

    //? if >=1.21.9 {
    private static KeyMapping.Category category() {
        return KeyMapping.Category.register(Identifier.fromNamespaceAndPath(ID, "main"));
    }
    //?} else {
    /*private static String category() {
        return "key.category.bindstack.main";
    }
    *///?}

    @Override
    public void onInitializeClient() {
        KeyMapping open = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.bindstack.open", InputConstants.UNKNOWN.getValue(), category()));
        ClientLifecycleEvents.CLIENT_STARTED.register(client -> Binds.started());
        ClientPlayConnectionEvents.JOIN.register((handler, sender, client) -> Places.joined(client));
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (open.consumeClick()) {
                BindStackScreen.open(new BindStackScreen(null));
            }
            Binds.tick();
            Places.tick(client);
            if (SelfTest.ENABLED) {
                SelfTest.tick(client);
            }
        });
    }
}
