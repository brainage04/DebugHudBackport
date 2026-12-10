package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Matrix4f;
import io.github.brainage04.debughudbackport.debug.render.DebugRenderers;
import io.github.brainage04.debughudbackport.debug.render.WorldPass;
import net.minecraft.client.Camera;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelRenderer.class)
public abstract class LevelRendererMixin {
    @Inject(method = "renderLevel", at = @At("HEAD"))
    private void debughudbackport$recordWorldPass(
            final PoseStack poseStack,
            final float partialTick,
            final long finishTime,
            final boolean renderBlockOutline,
            final Camera camera,
            final GameRenderer gameRenderer,
            final LightTexture lightTexture,
            final Matrix4f projection,
            final CallbackInfo ci) {
        WorldPass.record(poseStack.last().pose(), camera);
    }

    @Inject(
            method = "renderLevel",
            at =
                    @At(
                            value = "INVOKE",
                            target =
                                    "Lnet/minecraft/client/renderer/debug/DebugRenderer;render(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/client/renderer/MultiBufferSource$BufferSource;DDD)V"))
    private void debughudbackport$renderDebugRenderers(
            final PoseStack poseStack,
            final float partialTick,
            final long finishTime,
            final boolean renderBlockOutline,
            final Camera camera,
            final GameRenderer gameRenderer,
            final LightTexture lightTexture,
            final Matrix4f projection,
            final CallbackInfo ci) {
        DebugRenderers.render(poseStack.last().pose(), projection, partialTick);
    }
}
