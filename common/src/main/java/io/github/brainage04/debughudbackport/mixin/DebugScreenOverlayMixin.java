package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the two text columns of the 1.16.1 debug screen with the grouped layout. The fps/tps
 * charts that {@code DebugScreenOverlay.render} draws afterwards are left alone.
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin {
    @Inject(method = "drawGameInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$renderGroups(PoseStack poseStack, CallbackInfo ci) {
        DebugHudBackport.renderer().render(poseStack);
        ci.cancel();
    }

    @Inject(method = "drawSystemInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$skipSystemInformation(PoseStack poseStack, CallbackInfo ci) {
        ci.cancel();
    }
}
