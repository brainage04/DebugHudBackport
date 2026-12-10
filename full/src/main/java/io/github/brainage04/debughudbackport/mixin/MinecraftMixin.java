package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.debug.DebugOverlay;
import io.github.brainage04.debughudbackport.debug.GpuUtilization;
import net.minecraft.client.Minecraft;
import net.minecraft.util.profiling.ProfileResults;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the debug overlay after the screen and the toasts, as 26.4 does, and skips 1.16.1's
 * profiler pie, which is drawn in window pixels after the GUI: the overlay draws 26.4's version
 * instead ({@link DebugOverlay}). Also times each frame on the GPU for the {@code gpu_utilization}
 * entry.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(
            method = "runTick",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/gui/components/toasts/ToastComponent;render(Lcom/mojang/blaze3d/vertex/PoseStack;)V",
                            shift = At.Shift.AFTER))
    private void debughudbackport$renderDebugOverlay(final boolean tick, final CallbackInfo ci) {
        DebugOverlay.renderOnTop();
    }

    @Inject(method = "renderFpsMeter", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$skipVanillaPie(
            final PoseStack poseStack, final ProfileResults results, final CallbackInfo ci) {
        ci.cancel();
    }

    @Inject(
            method = "runTick",
            at = @At(value = "INVOKE", target = "Lnet/minecraft/client/MouseHandler;turnPlayer()V"))
    private void debughudbackport$beginGpuTimer(final boolean tick, final CallbackInfo ci) {
        GpuUtilization.beginFrame();
    }

    @Inject(
            method = "runTick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lcom/mojang/blaze3d/platform/Window;updateDisplay()V"))
    private void debughudbackport$endGpuTimer(final boolean tick, final CallbackInfo ci) {
        GpuUtilization.endFrame();
    }

    @ModifyArg(
            method = "runTick",
            at =
                    @At(
                            value = "INVOKE",
                            target = "Lnet/minecraft/util/FrameTimer;logFrameDuration(J)V"))
    private long debughudbackport$recordFrameDuration(final long frameDuration) {
        GpuUtilization.frameDuration(frameDuration);
        return frameDuration;
    }
}
