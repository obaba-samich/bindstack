package io.github.obabasamich.bindstack.gui;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else
/*import net.minecraft.client.gui.GuiGraphics;*/
import net.minecraft.network.chat.Component;

import java.util.List;

/** Drawing, with the same calls on every Minecraft version. Colours always include the alpha. */
public final class Gfx {
    //? if >=26.1 {
    private final GuiGraphicsExtractor graphics;
    //?} else
    /*private final GuiGraphics graphics;*/
    private final Font font = Minecraft.getInstance().font;
    private List<Component> tooltip = List.of();

    //? if >=26.1 {
    Gfx(GuiGraphicsExtractor graphics) {
    //?} else
    /*Gfx(GuiGraphics graphics) {*/
        this.graphics = graphics;
    }

    public static int width(String text) {
        return Minecraft.getInstance().font.width(text);
    }

    /** Cuts text that is too wide and ends it with dots. */
    public static String fit(String text, int width) {
        if (width(text) <= width) {
            return text;
        }
        return Minecraft.getInstance().font.plainSubstrByWidth(text, Math.max(0, width - width("..."))) + "...";
    }

    public void fill(int x, int y, int w, int h, int color) {
        graphics.fill(x, y, x + w, y + h, color);
    }

    public void outline(int x, int y, int w, int h, int color) {
        fill(x, y, w, 1, color);
        fill(x, y + h - 1, w, 1, color);
        fill(x, y + 1, 1, h - 2, color);
        fill(x + w - 1, y + 1, 1, h - 2, color);
    }

    public void text(String text, int x, int y, int color) {
        //? if >=26.1 {
        graphics.text(font, text, x, y, color);
        //?} else
        /*graphics.drawString(font, text, x, y, color);*/
    }

    public void centered(String text, int x, int y, int color) {
        text(text, x - width(text) / 2, y, color);
    }

    /** Text centred on a point, made smaller if it doesn't fit the width. */
    public void shrunk(String text, float x, float y, int width, int color) {
        float scale = Math.min(1, width / (float) Math.max(1, width(text)));
        //? if >=1.21.6 {
        graphics.pose().pushMatrix();
        graphics.pose().translate(x, y);
        graphics.pose().scale(scale, scale);
        text(text, -width(text) / 2, -4, color);
        graphics.pose().popMatrix();
        //?} else {
        /*graphics.pose().pushPose();
        graphics.pose().translate(x, y, 0);
        graphics.pose().scale(scale, scale, 1);
        text(text, -width(text) / 2, -4, color);
        graphics.pose().popPose();
        *///?}
    }

    public void clip(int x, int y, int w, int h) {
        graphics.enableScissor(x, y, x + w, y + h);
    }

    public void unclip() {
        graphics.disableScissor();
    }

    /** Shown over everything else once the screen is drawn. */
    public void tooltip(List<Component> lines) {
        tooltip = lines;
    }

    void drawTooltip(int mouseX, int mouseY) {
        if (!tooltip.isEmpty()) {
            //? if >=1.21.6 {
            graphics.setComponentTooltipForNextFrame(font, tooltip, mouseX, mouseY);
            //?} else
            /*graphics.renderComponentTooltip(font, tooltip, mouseX, mouseY);*/
        }
    }
}
