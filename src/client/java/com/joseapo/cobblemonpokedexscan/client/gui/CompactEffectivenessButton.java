package com.joseapo.cobblemonpokedexscan.client.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.text.Text;

/** Native button style with a fitted label for the narrow Pokédex panel. */
public final class CompactEffectivenessButton extends ButtonWidget {
    public CompactEffectivenessButton(int x, int y, int width, int height, Text message, PressAction onPress) {
        super(x, y, width, height, message, onPress, DEFAULT_NARRATION_SUPPLIER);
    }

    @Override
    public void drawMessage(DrawContext context, TextRenderer textRenderer, int color) {
        int labelWidth = textRenderer.getWidth(getMessage());
        float scale = Math.min(1.0F, (getWidth() - 8.0F) / Math.max(1, labelWidth));
        context.getMatrices().push();
        context.getMatrices().translate(getX() + getWidth() / 2.0F, getY() + getHeight() / 2.0F, 0);
        context.getMatrices().scale(scale, scale, 1.0F);
        context.drawTextWithShadow(textRenderer, getMessage(), -labelWidth / 2, -textRenderer.fontHeight / 2, color);
        context.getMatrices().pop();
    }
}
