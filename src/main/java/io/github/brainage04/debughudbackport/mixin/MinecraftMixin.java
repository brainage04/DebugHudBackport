package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.platform.Window;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * 26.4 raises the profiler pie above the fps/tps charts when they are shown
 * ({@code profilerPieChart.setBottomOffset(tpsChart.getFullHeight())}); 1.16.1 draws it at a
 * fixed height, so the two overlap.
 */
@Mixin(Minecraft.class)
public abstract class MinecraftMixin {
    /** 1.16.1's charts are 60 GUI pixels tall with a 9-pixel min/avg/max line above them. */
    private static final int CHART_FULL_HEIGHT = 60 + 9 + 1;

    @Shadow
    @Final
    private Window window;

    @Shadow
    @Final
    public Options options;

    /** The pie's vertical centre ({@code k = window.getHeight() - 320}), in window pixels. */
    @ModifyVariable(method = "renderFpsMeter", at = @At("STORE"), ordinal = 2)
    private int debughudbackport$raiseAboveCharts(int pieCentreY) {
        if (options.renderFpsChart) {
            return pieCentreY - (int) Math.round(CHART_FULL_HEIGHT * window.getGuiScale());
        }
        return pieCentreY;
    }
}
