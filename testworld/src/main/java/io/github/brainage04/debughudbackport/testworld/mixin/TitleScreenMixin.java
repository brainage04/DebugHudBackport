package io.github.brainage04.debughudbackport.testworld.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.TitleScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(TitleScreen.class)
public abstract class TitleScreenMixin {
    @Unique private static boolean debughudbackport$opened;

    @Inject(method = "render", at = @At("TAIL"))
    private void debughudbackport$openTestWorld(
            final PoseStack poseStack,
            final int mouseX,
            final int mouseY,
            final float partialTick,
            final CallbackInfo ci) {
        final String world = System.getProperty("dhb.testworld");
        final Minecraft minecraft = Minecraft.getInstance();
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
