package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.debug.ProfilerPieChart;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.util.profiling.ProfileResults;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Draws 26.4's profiler pie after the fps/tps charts that {@code DebugScreenOverlay.render} draws. */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayPieMixin {
    @Shadow
    @Final
    private Minecraft minecraft;

    @Inject(method = "render", at = @At("TAIL"))
    private void debughudbackport$renderProfilerPie(PoseStack poseStack, CallbackInfo ci) {
        ProfileResults results = minecraft.fpsPieResults;
        if (results == null || !minecraft.options.renderDebugCharts) {
            return;
        }
        minecraft.getProfiler().push("profilerPie");
        int bottomOffset = minecraft.options.renderFpsChart
                ? ProfilerPieChart.CHART_FULL_HEIGHT
                : ProfilerPieChart.DEFAULT_BOTTOM_OFFSET;
        ProfilerPieChart.render(
                poseStack,
                minecraft.font,
                results,
                minecraft.debugPath,
                minecraft.getWindow().getGuiScaledWidth(),
                minecraft.getWindow().getGuiScaledHeight(),
                bottomOffset);
        minecraft.getProfiler().pop();
    }
}
