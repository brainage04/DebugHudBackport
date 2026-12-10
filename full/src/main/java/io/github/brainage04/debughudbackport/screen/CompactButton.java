package io.github.brainage04.debughudbackport.screen;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;

/**
 * A button shorter than 1.16.1's 20-pixel texture, like 26.4's 16-pixel status buttons. Vanilla
 * would crop the texture's bottom border; this draws its top and bottom halves instead.
 */
final class CompactButton extends Button {

    private static final float ALPHA_SCALE = 255.0F;
    private static final int BUTTON_TEXTURE_WIDTH = 200;
    private static final int ALPHA_SHIFT = 24;
    private static final int TEXT_HEIGHT = 8;
    private static final int TEXTURE_HEIGHT = 20;

    CompactButton(
            final int x,
            final int y,
            final int width,
            final int height,
            final Component message,
            final OnPress onPress) {
        super(x, y, width, height, message, onPress);
    }

    @Override
    public void renderButton(
            final PoseStack poseStack,
            final int mouseX,
            final int mouseY,
            final float partialTick) {
        final Minecraft minecraft = Minecraft.getInstance();
        minecraft.getTextureManager().bind(WIDGETS_LOCATION);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, this.alpha);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        final int v = 46 + this.getYImage(this.isHovered()) * TEXTURE_HEIGHT;
        final int halfWidth = this.width / 2;
        final int topHeight = this.height / 2;
        final int bottomHeight = this.height - topHeight;
        final int bottomV = v + TEXTURE_HEIGHT - bottomHeight;
        this.blit(poseStack, this.x, this.y, 0, v, halfWidth, topHeight);
        this.blit(
                poseStack,
                this.x + halfWidth,
                this.y,
                BUTTON_TEXTURE_WIDTH - halfWidth,
                v,
                halfWidth,
                topHeight);
        this.blit(poseStack, this.x, this.y + topHeight, 0, bottomV, halfWidth, bottomHeight);
        this.blit(
                poseStack,
                this.x + halfWidth,
                this.y + topHeight,
                BUTTON_TEXTURE_WIDTH - halfWidth,
                bottomV,
                halfWidth,
                bottomHeight);
        final int color = this.active ? 0xFFFFFF : 0xA0A0A0;
        this.drawCenteredString(
                poseStack,
                minecraft.font,
                this.getMessage(),
                this.x + this.width / 2,
                this.y + (this.height - TEXT_HEIGHT) / 2,
                color | Mth.ceil(this.alpha * ALPHA_SCALE) << ALPHA_SHIFT);
    }
}
