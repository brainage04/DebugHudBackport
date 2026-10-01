package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.Minecraft;
import net.minecraft.util.profiling.ProfileResults;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Skips 1.16.1's profiler pie, which is drawn in window pixels after the GUI. The mod draws
 * 26.4's version with the debug overlay instead ({@link DebugScreenOverlayPieMixin}).
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    @Inject(method = "renderFpsMeter", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$skipVanillaPie(PoseStack poseStack, ProfileResults results, CallbackInfo ci) {
        ci.cancel();
    }
}
