package io.github.brainage04.debughudbackport.speedrun;

import io.github.brainage04.debughudbackport.DebugHudBackport;
import io.github.brainage04.debughudbackport.debug.DebugScreenRenderer;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import java.util.Arrays;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.minecraft.client.Minecraft;

public final class DebugHudBackportSpeedrunClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        Minecraft minecraft = Minecraft.getInstance();
        DebugHudBackport.setRenderer(
                new DebugScreenRenderer(minecraft, new SpeedrunEntries(), () -> helpLines(minecraft), InfoParity.VANILLA));
        DebugHudBackport.LOGGER.info("Debug screen backport (speedrun edition) initialised.");
    }

    /** Vanilla 1.16.1's last two F3 lines, word for word. */
    private static List<String> helpLines(Minecraft minecraft) {
        boolean integratedServer = minecraft.getSingleplayerServer() != null;
        return Arrays.asList(
                "Debug: Pie [shift]: "
                        + (minecraft.options.renderDebugCharts ? "visible" : "hidden")
                        + (integratedServer ? " FPS + TPS" : " FPS")
                        + " [alt]: "
                        + (minecraft.options.renderFpsChart ? "visible" : "hidden"),
                "For help: press F3 + Q");
    }
}
