package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.debug.DebugOverlay;
import net.minecraft.client.gui.screens.LoadingOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Tells the debug overlay when the game's resource load is done: the first loading overlay starts
 * fading out then, which is when 26.4's {@code Minecraft.isGameLoadFinished} turns true.
 */
@Mixin(LoadingOverlay.class)
public abstract class LoadingOverlayMixin {
    @Shadow private long fadeOutStart;

    @Inject(method = "render", at = @At("TAIL"))
    private void debughudbackport$gameLoadFinished(
            final PoseStack poseStack,
            final int mouseX,
            final int mouseY,
            final float partialTick,
            final CallbackInfo ci) {
        if (this.fadeOutStart != -1L) {
            DebugOverlay.gameLoadFinished();
        }
    }
}
