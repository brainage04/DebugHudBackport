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
    private static final int TEXTURE_HEIGHT = 20;

    CompactButton(int x, int y, int width, int height, Component message, OnPress onPress) {
        super(x, y, width, height, message, onPress);
    }

    @Override
    public void renderButton(PoseStack poseStack, int mouseX, int mouseY, float partialTick) {
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getTextureManager().bind(WIDGETS_LOCATION);
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, alpha);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableDepthTest();
        int v = 46 + getYImage(isHovered()) * TEXTURE_HEIGHT;
        int halfWidth = width / 2;
        int topHeight = height / 2;
        int bottomHeight = height - topHeight;
        int bottomV = v + TEXTURE_HEIGHT - bottomHeight;
        blit(poseStack, x, y, 0, v, halfWidth, topHeight);
        blit(poseStack, x + halfWidth, y, 200 - halfWidth, v, halfWidth, topHeight);
        blit(poseStack, x, y + topHeight, 0, bottomV, halfWidth, bottomHeight);
        blit(poseStack, x + halfWidth, y + topHeight, 200 - halfWidth, bottomV, halfWidth, bottomHeight);
        int color = active ? 0xFFFFFF : 0xA0A0A0;
        drawCenteredString(poseStack, minecraft.font, getMessage(), x + width / 2, y + (height - 8) / 2,
                color | Mth.ceil(alpha * 255.0F) << 24);
    }
}
