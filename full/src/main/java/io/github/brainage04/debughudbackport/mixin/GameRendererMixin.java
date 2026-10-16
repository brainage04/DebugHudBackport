package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.debug.render.DebugCrosshairRenderer;
import io.github.brainage04.debughudbackport.debug.render.WorldPass;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GameRenderer;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws 26.4's 3D crosshair after the hand, as 26.4 does, instead of in the GUI. */
@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void debughudbackport$render3dCrosshair(float partialTick, long finishTime, PoseStack poseStack, CallbackInfo ci) {
        if (DebugHudBackportClient.entries().isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)
                && minecraft.options.thirdPersonView == 0
                && !minecraft.options.hideGui
                && WorldPass.camera() != null) {
            Matrix4f hudProjection = ((GameRenderer) (Object) this).getProjectionMatrix(WorldPass.camera(), partialTick, false);
            DebugCrosshairRenderer.render(WorldPass.modelView(), hudProjection, WorldPass.camera());
        }
    }
}
