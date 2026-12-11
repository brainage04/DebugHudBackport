package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.platform.Window;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntrySystemSpecs implements IDebugScreenEntry {
    private final EnumInfoParity parity;

    public DebugEntrySystemSpecs(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final Window window = Minecraft.getInstance().getWindow();
        final String vendor = GlUtil.getVendor();
        final double pixelDensity =
                window.getScreenWidth() == 0
                        ? 1.0
                        : (double) window.getWidth() / window.getScreenWidth();
        if (displayer.vanillaShows(EnumLine.JAVA)) {
            displayer.addFactToGroup(
                    DebugGroups.SYSTEM_SPECS,
                    "Java",
                    fact -> {
                        fact.value(System.getProperty("java.version"));
                        if (this.parity == EnumInfoParity.VANILLA) {
                            fact.text(" ")
                                    .value(Minecraft.getInstance().is64Bit() ? "64bit" : "32bit");
                        }
                    });
        }
        if (displayer.vanillaShows(EnumLine.CPU)) {
            displayer.addFactToGroup(
                    DebugGroups.SYSTEM_SPECS, "CPU", fact -> fact.value(GlUtil.getCpuInfo()));
        }
        if (displayer.vanillaShows(EnumLine.DISPLAY)) {
            displayer.addFactToGroup(
                    DebugGroups.SYSTEM_SPECS,
                    "Display",
                    fact ->
                            fact.value(window.getWidth())
                                    .text("x")
                                    .value(window.getHeight())
                                    .text(" (")
                                    .value(vendor)
                                    .text(")"));
        }
        if (this.parity == EnumInfoParity.MODERN) {
            displayer.addFactToGroup(
                    DebugGroups.SYSTEM_SPECS,
                    "Window",
                    fact ->
                            fact.value(window.getScreenWidth())
                                    .text("x")
                                    .value(window.getScreenHeight())
                                    .text(" (")
                                    .formattedValue("%.2f", pixelDensity)
                                    .text("x pixel density)"));
        }
        if (displayer.vanillaShows(EnumLine.GL_RENDERER)) {
            displayer.addToGroup(DebugGroups.SYSTEM_SPECS, GlUtil.getRenderer());
        }
        if (displayer.vanillaShows(EnumLine.GL_VERSION)) {
            displayer.addToGroup(DebugGroups.SYSTEM_SPECS, "OpenGL " + GlUtil.getOpenGLVersion());
        }
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
