package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.platform.GlUtil;
import com.mojang.blaze3d.platform.Window;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import java.util.Arrays;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntrySystemSpecs implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Window window = Minecraft.getInstance().getWindow();
        String vendor = GlUtil.getVendor();
        double pixelDensity = window.getScreenWidth() == 0 ? 1.0 : (double) window.getWidth() / window.getScreenWidth();
        displayer.addFactToGroup(DebugGroups.SYSTEM_SPECS, "Java", fact -> fact.value(System.getProperty("java.version")));
        displayer.addFactToGroup(DebugGroups.SYSTEM_SPECS, "CPU", fact -> fact.value(GlUtil.getCpuInfo()));
        displayer.addFactToGroup(DebugGroups.SYSTEM_SPECS, "Display", fact -> fact.value(window.getWidth())
                .text("x")
                .value(window.getHeight())
                .text(" (")
                .value(vendor)
                .text(")"));
        displayer.addFactToGroup(DebugGroups.SYSTEM_SPECS, "Window", fact -> fact.value(window.getScreenWidth())
                .text("x")
                .value(window.getScreenHeight())
                .text(" (")
                .formattedValue("%.2f", pixelDensity)
                .text("x pixel density)"));
        displayer.addToGroup(DebugGroups.SYSTEM_SPECS, Arrays.asList(
                GlUtil.getRenderer(),
                "OpenGL " + GlUtil.getOpenGLVersion()));
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
