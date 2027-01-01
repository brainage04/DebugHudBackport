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

@Mixin(GameRenderer.class)
public abstract class GameRendererMixin {
    @Shadow @Final private Minecraft minecraft;

    @Inject(method = "renderLevel", at = @At("RETURN"))
    private void debughudbackport$render3dCrosshair(
            final float partialTick,
            final long finishTime,
            final PoseStack poseStack,
            final CallbackInfo ci) {
        if (DebugHudBackportClient.entries()
                        .isCurrentlyEnabled(DebugScreenEntries.THREE_DIMENSIONAL_CROSSHAIR)
                && this.minecraft.options.thirdPersonView == 0
                && !this.minecraft.options.hideGui
                && WorldPass.camera() != null) {
            final Matrix4f hudProjection =
                    ((GameRenderer) (Object) this)
                            .getProjectionMatrix(WorldPass.camera(), partialTick, false);
            DebugCrosshairRenderer.render(WorldPass.modelView(), hudProjection, WorldPass.camera());
        }
    }
}
