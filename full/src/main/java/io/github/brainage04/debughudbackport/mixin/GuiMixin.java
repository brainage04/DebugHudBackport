package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.debug.DebugOverlayScale;
import io.github.brainage04.debughudbackport.debug.render.ChunkLoadStatusMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Gui;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the entries set to "Always" while the debug overlay (F3) is closed. The crosshair follows
 * 26.4: no GUI crosshair while the 3d_crosshair entry is shown (it is drawn in the world pass by
 * {@link GameRendererMixin}), otherwise the normal crosshair, even with F3 open.
 */
@Mixin(Gui.class)
public abstract class GuiMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/Gui;renderEffects(Lcom/mojang/blaze3d/vertex/PoseStack;)V",
                    shift = At.Shift.AFTER))
    private void debughudbackport$renderAlwaysOnEntries(PoseStack poseStack, float partialTick, CallbackInfo ci) {
        if (!minecraft.options.renderDebug) {
            DebugHudBackport.renderer().render(poseStack, null);
            // 26.4 draws the server chunk map with the rest of the overlay, F3 open or not.
            if (DebugHudBackportClient.entries().isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_CHUNKS_ON_SERVER)) {
                DebugOverlayScale.push();
                ChunkLoadStatusMap.render(poseStack, DebugOverlayScale.width() / 2, DebugOverlayScale.height() / 2);
                DebugOverlayScale.pop();
            }
        }
    }

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$hideCrosshairFor3dCrosshair(PoseStack poseStack, CallbackInfo ci) {
        if (DebugHudBackportClient.entries().isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)) {
            ci.cancel();
        }
    }

    /** 1.16.1 swaps in its own 3D crosshair while F3 is open; 26.4's is an entry instead. */
    @Redirect(method = "renderCrosshair", at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;renderDebug:Z"))
    private boolean debughudbackport$neverVanilla3dCrosshair(Options options) {
        return false;
    }
}
