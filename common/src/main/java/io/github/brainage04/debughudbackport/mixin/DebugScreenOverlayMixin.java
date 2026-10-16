package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the two text columns of the 1.16.1 debug screen with the grouped layout. The fps/tps
 * charts that {@code DebugScreenOverlay.render} draws afterwards are left alone. When the renderer
 * leaves the screen to vanilla (the speedrun edition, when its groups would not fit), vanilla's
 * own columns are drawn instead.
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin {
    @Unique
    private boolean debughudbackport$drewGroups;

    @Inject(method = "drawGameInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$renderGroups(PoseStack poseStack, CallbackInfo ci) {
        debughudbackport$drewGroups = DebugHudBackport.renderer().render(poseStack);
        if (debughudbackport$drewGroups) {
            ci.cancel();
        }
    }

    @Inject(method = "drawSystemInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$skipSystemInformation(PoseStack poseStack, CallbackInfo ci) {
        if (debughudbackport$drewGroups) {
            ci.cancel();
        }
    }
}
