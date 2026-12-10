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

/**
 * Takes the debug overlay out of {@code Gui.render}: 26.4 draws it over the screen and the toasts,
 * world or not, so {@link MinecraftMixin} draws it there. The crosshair follows 26.4 too: no GUI
 * crosshair while the 3d_crosshair entry is shown (it is drawn in the world pass by {@link
 * GameRendererMixin}), otherwise the normal crosshair, even with F3 open.
 */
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

    /**
     * 1.16.1 swaps in its own 3D crosshair while F3 is open; 26.4's is an entry instead. Only one
     * mod can redirect this field read, and another F3 replacement (BetterF3) redirects it to hide
     * the same crosshair, so this is not required: if the other redirect is applied first, it has
     * the same effect and the game starts instead of failing.
     */
    @Redirect(
            method = "renderCrosshair",
            at = @At(value = "FIELD", target = "Lnet/minecraft/client/Options;renderDebug:Z"),
            require = 0)
    private boolean debughudbackport$neverVanilla3dCrosshair(final Options options) {
        return false;
    }
}
