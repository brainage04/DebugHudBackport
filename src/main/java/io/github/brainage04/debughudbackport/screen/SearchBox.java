package io.github.brainage04.debughudbackport.screen;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * 26.4's search field: the frame fills the widget's bounds (1.16.1 draws it one pixel outside),
 * text starts 4 pixels in, and a grey italic hint shows while it is empty and unfocused.
 */
final class SearchBox extends EditBox {
    private static final int PADDING = 4;
    private final Font font;
    private final Component hint;

    SearchBox(Font font, int x, int y, int width, int height, Component hint) {
        // Unbordered 1.16.1 EditBoxes draw text at (x, y); the frame is drawn here instead.
        super(font, x + PADDING, y, width - 2 * PADDING, height, hint);
        this.font = font;
        this.hint = hint.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
        setBordered(false);
    }

    @Override
    public void renderButton(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        if (!isVisible()) {
            return;
        }
        int left = x - PADDING;
        int right = x + width + PADDING;
        fill(poseStack, left, y, right, y + height, isFocused() ? 0xFFFFFFFF : 0xFFA0A0A0);
        fill(poseStack, left + 1, y + 1, right - 1, y + height - 1, 0xFF000000);
        int textY = y + (height - 8) / 2;
        if (getValue().isEmpty() && !isFocused()) {
            font.drawShadow(poseStack, hint, x, textY, 0xFFFFFF);
        }
        // The unbordered renderer draws at this.y; shift it to the vertically centred text line.
        int widgetY = y;
        y = textY;
        try {
            super.renderButton(poseStack, mouseX, mouseY, partialTick);
        } finally {
            y = widgetY;
        }
    }

    @Override
    public boolean isMouseOver(double mouseX, double mouseY) {
        return isVisible() && mouseX >= x - PADDING && mouseX < x + width + PADDING && mouseY >= y && mouseY < y + height;
    }

    /** Clicks on the 4-pixel padding count as clicks on the nearest text position. */
    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        double clampedX = isMouseOver(mouseX, mouseY) ? Mth.clamp(mouseX, x, x + width - 1) : mouseX;
        return super.mouseClicked(clampedX, mouseY, button);
    }
}
