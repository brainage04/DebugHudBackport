package io.github.brainage04.debughudbackport.testworld.mixin;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import com.mojang.blaze3d.vertex.PoseStack;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Opens the world named by {@code -Ddhb.testworld} the first time the title screen is drawn with no
 * resource-loading overlay in front of it. The world is opened on the next tick, outside rendering.
 * {@code -Ddhb.testworld.join=false} keeps the game on the title screen (the bridge still runs), for
 * checking what the debug overlay shows outside a world.
 */
@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Unique
    private static boolean debughudbackport$opened;

    @Inject(method = "render", at = @At("TAIL"))
    private void debughudbackport$openTestWorld(PoseStack poseStack, int mouseX, int mouseY, float partialTick, CallbackInfo ci) {
        String world = System.getProperty("dhb.testworld");
        Minecraft minecraft = Minecraft.getInstance();
        if (world == null
                || "false".equals(System.getProperty("dhb.testworld.join"))
                || debughudbackport$opened
                || minecraft.getOverlay() != null) {
            return;
        }
        debughudbackport$opened = true;
        minecraft.tell(() -> minecraft.loadLevel(world));
    }
}
