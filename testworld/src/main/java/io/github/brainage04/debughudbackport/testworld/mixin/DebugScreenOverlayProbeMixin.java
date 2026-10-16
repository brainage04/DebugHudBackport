package io.github.brainage04.debughudbackport.testworld.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.testworld.F3Probe;
import java.util.List;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Applies {@code -Ddhb.f3probe} ({@link F3Probe}) to vanilla's two F3 lists, as other mods change them,
 * and tells it where a debug overlay frame starts and ends.
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayProbeMixin {
    @Inject(method = "getGameInformation", at = @At("RETURN"))
    private void debughudbackport$probeGame(CallbackInfoReturnable<List<String>> cir) {
        F3Probe.changeGameList(cir.getReturnValue());
    }

    @Inject(method = "getSystemInformation", at = @At("RETURN"))
    private void debughudbackport$probeSystem(CallbackInfoReturnable<List<String>> cir) {
        F3Probe.changeSystemList(cir.getReturnValue());
    }

    @Inject(method = "render", at = @At("HEAD"))
    private void debughudbackport$frameStart(PoseStack poseStack, CallbackInfo ci) {
        F3Probe.beginFrame();
    }

    @Inject(method = "render", at = @At("RETURN"))
    private void debughudbackport$frameEnd(PoseStack poseStack, CallbackInfo ci) {
        F3Probe.endFrame();
    }
}
