package io.github.brainage04.debughudbackport;

import io.github.brainage04.debughudbackport.debug.DebugGuiScaleOption;
import io.github.brainage04.debughudbackport.debug.DebugOverlayScale;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntryList;
import io.github.brainage04.debughudbackport.debug.DebugScreenRenderer;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;

public final class DebugHudBackportClient implements ClientModInitializer {
    public static final String MOD_ID = "debughudbackport";

    private static DebugScreenEntryList entries;

    @Override
    public void onInitializeClient() {
        entries =
                new DebugScreenEntryList(
                        FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"));
        final Minecraft minecraft = Minecraft.getInstance();
        DebugOverlayScale.setSetting(DebugGuiScaleOption::get);
        DebugHudBackport.setRenderer(
                new DebugScreenRenderer(
                        minecraft, entries, () -> helpLines(minecraft), EnumInfoParity.MODERN));
        DebugHudBackport.LOGGER.info("Debug screen backport initialised.");
    }

    public static DebugScreenEntryList entries() {
        return entries;
    }

    private static List<String> helpLines(final Minecraft minecraft) {
        if (!entries.isOverlayVisible()) {
            return Collections.emptyList();
        }
        return Arrays.asList(
                "Debug charts: "
                        + formatChart("1", "Profiler", minecraft.options.renderDebugCharts)
                        + "; "
                        + formatChart(
                                "2",
                                minecraft.getSingleplayerServer() != null ? "fps + tps" : "fps",
                                minecraft.options.renderFpsChart),
                "To edit: press [F3+F6]");
    }

    private static String formatChart(final String key, final String name, final boolean visible) {
        return "[F3+" + key + "] " + name + " " + (visible ? "visible" : "hidden");
    }
}
