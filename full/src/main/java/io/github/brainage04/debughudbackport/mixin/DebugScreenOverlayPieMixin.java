package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugCharts;
import io.github.brainage04.debughudbackport.debug.DebugOverlayScale;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.debug.ProfilerPieChart;
import io.github.brainage04.debughudbackport.debug.render.ChunkLoadStatusMap;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.util.FrameTimer;
import net.minecraft.util.profiling.ProfileResults;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Draws the whole overlay (text, fps/tps charts, chunk map, pie) at 26.4's debug overlay GUI scale,
 * and adds 26.4's server chunk map and profiler pie after the charts that
 * {@code DebugScreenOverlay.render} draws.
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayPieMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "render", at = @At("HEAD"))
    private void debughudbackport$beginOverlayScale(PoseStack poseStack, CallbackInfo ci) {
        DebugOverlayScale.push();
    }

    @Redirect(
            method = {"render", "drawChart"},
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getGuiScaledWidth()I"),
            require = 1)
    private int debughudbackport$overlayWidth(Window window) {
        return DebugOverlayScale.width();
    }

    @Redirect(
            method = {"render", "drawChart"},
            at = @At(value = "INVOKE", target = "Lcom/mojang/blaze3d/platform/Window;getGuiScaledHeight()I"),
            require = 1)
    private int debughudbackport$overlayHeight(Window window) {
        return DebugOverlayScale.height();
    }

    /** 26.4's charts instead of 1.16.1's: fps on the left, tps on the right, each at most 242 wide. */
    @Redirect(
            method = "render",
            at = @At(
                    value = "INVOKE",
                    target = "Lnet/minecraft/client/gui/components/DebugScreenOverlay;drawChart(Lcom/mojang/blaze3d/vertex/PoseStack;Lnet/minecraft/util/FrameTimer;IIZ)V"),
            require = 2)
    private void debughudbackport$drawChart(
            DebugScreenOverlay overlay, PoseStack poseStack, FrameTimer timer, int x, int maxWidth, boolean fps) {
        int screenWidth = DebugOverlayScale.width();
        int width = DebugCharts.width(screenWidth / 2);
        if (fps) {
            DebugCharts.renderFps(poseStack, minecraft.font, timer, 0, width, DebugOverlayScale.height());
        } else {
            DebugCharts.renderTps(poseStack, minecraft.font, timer, screenWidth - width, width, DebugOverlayScale.height());
        }
    }

    @Inject(method = "render", at = @At("TAIL"))
    private void debughudbackport$renderMapAndPie(PoseStack poseStack, CallbackInfo ci) {
        if (DebugHudBackportClient.entries().isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_CHUNKS_ON_SERVER)) {
            ChunkLoadStatusMap.render(poseStack, DebugOverlayScale.width() / 2, DebugOverlayScale.height() / 2);
        }
        ProfileResults results = minecraft.fpsPieResults;
        if (results != null && minecraft.options.renderDebugCharts) {
            minecraft.getProfiler().push("profilerPie");
            int bottomOffset = minecraft.options.renderFpsChart
                    ? ProfilerPieChart.CHART_FULL_HEIGHT
                    : ProfilerPieChart.DEFAULT_BOTTOM_OFFSET;
            ProfilerPieChart.render(
                    poseStack,
                    minecraft.font,
                    results,
                    minecraft.debugPath,
                    DebugOverlayScale.width(),
                    DebugOverlayScale.height(),
                    bottomOffset);
            minecraft.getProfiler().pop();
        }
        DebugOverlayScale.pop();
    }
}
