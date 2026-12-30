package io.github.obabasamich.bindstack.game;

import io.github.obabasamich.bindstack.BindStack;
import io.github.obabasamich.bindstack.core.Settings;
import io.github.obabasamich.bindstack.gui.BindStackScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.chat.Component;
import net.minecraft.world.level.storage.LevelResource;

import java.io.IOException;

/** Loads the preset of a server or world on joining it. */
public final class Places {
    private static Component message;

    private Places() {
    }

    /** The server or world the player is in as {@code server:address} or {@code world:folder}, or empty. */
    public static String current(Minecraft client) {
        if (client.level == null) {
            return "";
        }
        if (client.getSingleplayerServer() != null) {
            return "world:" + client.getSingleplayerServer().getWorldPath(LevelResource.ROOT).toAbsolutePath().normalize().getFileName();
        }
        ServerData server = client.getCurrentServer();
        return server == null || server.ip == null ? "" : Settings.place("server:" + server.ip);
    }

    public static void joined(Minecraft client) {
        String preset = Binds.settings().presetFor(current(client));
        if (preset.isEmpty() || preset.equals(Binds.settings().preset) && !Presets.isModified()) {
            return;
        }
        try {
            Presets.load(preset);
            message = Component.translatable("bindstack.switched", preset);
        } catch (IOException e) {
            BindStack.LOGGER.warn("Can't load preset {}", preset, e);
            message = Component.translatable("bindstack.switch_failed", preset);
        }
    }

    public static void tick(Minecraft client) {
        // Wait until the loading screen is gone
        if (message != null && client.player != null && BindStackScreen.current() == null) {
            //? if >=26.1 {
            client.player.sendOverlayMessage(message);
            //?} else
            /*client.player.displayClientMessage(message, true);*/
            message = null;
        }
    }
}
