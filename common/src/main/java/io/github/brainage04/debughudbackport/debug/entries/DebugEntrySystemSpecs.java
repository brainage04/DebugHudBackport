package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.platform.Window;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntrySystemSpecs implements DebugScreenEntry {
    private final InfoParity parity;

    /** {@link InfoParity#VANILLA} leaves out the window size and pixel density, which 1.16.1's F3 does not show. */
    public DebugEntrySystemSpecs(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Window window = Minecraft.getInstance().getWindow();
        String vendor = GlUtil.getVendor();
        double pixelDensity = window.getScreenWidth() == 0 ? 1.0 : (double) window.getWidth() / window.getScreenWidth();
        if (displayer.vanillaShows(Line.JAVA)) {
            displayer.addFactToGroup(DebugGroups.SYSTEM_SPECS, "Java", fact -> {
                fact.value(System.getProperty("java.version"));
                if (parity == InfoParity.VANILLA) {
                    // Vanilla: "Java: <version> <64|32>bit".
                    fact.text(" ").value(Minecraft.getInstance().is64Bit() ? "64bit" : "32bit");
                }
            });
        }
        if (displayer.vanillaShows(Line.CPU)) {
            displayer.addFactToGroup(DebugGroups.SYSTEM_SPECS, "CPU", fact -> fact.value(GlUtil.getCpuInfo()));
        }
        if (displayer.vanillaShows(Line.DISPLAY)) {
            displayer.addFactToGroup(DebugGroups.SYSTEM_SPECS, "Display", fact -> fact.value(window.getWidth())
                    .text("x")
                    .value(window.getHeight())
                    .text(" (")
                    .value(vendor)
                    .text(")"));
        }
        if (parity == InfoParity.MODERN) {
            displayer.addFactToGroup(DebugGroups.SYSTEM_SPECS, "Window", fact -> fact.value(window.getScreenWidth())
                    .text("x")
                    .value(window.getScreenHeight())
                    .text(" (")
                    .formattedValue("%.2f", pixelDensity)
                    .text("x pixel density)"));
        }
        if (displayer.vanillaShows(Line.GL_RENDERER)) {
            displayer.addToGroup(DebugGroups.SYSTEM_SPECS, GlUtil.getRenderer());
        }
        if (displayer.vanillaShows(Line.GL_VERSION)) {
            displayer.addToGroup(DebugGroups.SYSTEM_SPECS, "OpenGL " + GlUtil.getOpenGLVersion());
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
