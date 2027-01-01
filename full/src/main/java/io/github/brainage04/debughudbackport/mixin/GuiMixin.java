package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import net.minecraft.client.Options;
import net.minecraft.client.gui.Gui;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Gui.class)
public abstract class GuiMixin {
    @Redirect(
            method = "render",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/components/DebugScreenOverlay;render(Lcom/mojang/blaze3d/vertex/PoseStack;)V"))
    private void debughudbackport$skipVanillaOverlay(
            final DebugScreenOverlay overlay, final PoseStack poseStack) {}

    @Inject(method = "renderCrosshair", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$hideCrosshairFor3dCrosshair(
            final PoseStack poseStack, final CallbackInfo ci) {
        if (DebugHudBackportClient.entries()
                .isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)) {
            ci.cancel();
        }
    }

    // BetterF3 may already redirect this read, so require no match (docs/COMPATIBILITY.md:17).
    @Redirect(
            method = "renderCrosshair",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;renderDebug:Z"),
            require = 0)
    private boolean debughudbackport$neverVanilla3dCrosshair(final Options options) {
        return false;
    }
}
