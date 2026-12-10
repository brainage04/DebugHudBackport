package io.github.brainage04.debughudbackport.screen;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

final class SearchBox extends EditBox {

    private static final int UNFOCUSED_BORDER_COLOR = 0xFFA0A0A0;
    private static final int BACKGROUND_COLOR = 0xFF000000;
    private static final int HINT_COLOR = 0xFFFFFF;
    private static final int PADDING = 4;
    private final Font font;
    private final Component hint;

    SearchBox(
            final Font font,
            final int x,
            final int y,
            final int width,
            final int height,
            final Component hint) {
        // Unbordered 1.16.1 EditBoxes draw text at (x, y); the frame is drawn here instead.
        super(font, x + PADDING, y, width - 2 * PADDING, height, hint);
        this.font = font;
        this.hint = hint.copy().withStyle(ChatFormatting.GRAY, ChatFormatting.ITALIC);
        this.setBordered(false);
    }

    @Override
    public void renderButton(
            final PoseStack poseStack,
            final int mouseX,
            final int mouseY,
            final float partialTick) {
        if (!this.isVisible()) {
            return;
        }
        final int left = this.x - PADDING;
        final int right = this.x + this.width + PADDING;
        fill(
                poseStack,
                left,
                this.y,
                right,
                this.y + this.height,
                this.isFocused() ? 0xFFFFFFFF : UNFOCUSED_BORDER_COLOR);
        fill(
                poseStack,
                left + 1,
                this.y + 1,
                right - 1,
                this.y + this.height - 1,
                BACKGROUND_COLOR);
        final int textY = this.y + (this.height - 8) / 2;
        if (this.getValue().isEmpty() && !this.isFocused()) {
            this.font.drawShadow(poseStack, this.hint, this.x, textY, HINT_COLOR);
        }
        // The unbordered renderer draws at this.y; shift it to the vertically centred text line.
        final int widgetY = this.y;
        this.y = textY;
        try {
            super.renderButton(poseStack, mouseX, mouseY, partialTick);
        } finally {
            this.y = widgetY;
        }
    }

    @Override
    public boolean isMouseOver(final double mouseX, final double mouseY) {
        return this.isVisible()
                && mouseX >= this.x - PADDING
                && mouseX < this.x + this.width + PADDING
                && mouseY >= this.y
                && mouseY < this.y + this.height;
    }

    @Override
    public boolean mouseClicked(final double mouseX, final double mouseY, final int button) {
        final double clampedX =
                this.isMouseOver(mouseX, mouseY)
                        ? Mth.clamp(mouseX, this.x, this.x + this.width - 1)
                        : mouseX;
        return super.mouseClicked(clampedX, mouseY, button);
    }
}
