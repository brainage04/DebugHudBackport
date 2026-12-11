package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.platform.Monitor;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Option;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryFps implements IDebugScreenEntry {
    private final EnumInfoParity parity;

    public DebugEntryFps(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        if (!displayer.vanillaShows(EnumLine.FPS)) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        if (this.parity == EnumInfoParity.VANILLA) {
            displayer.addPriorityLine(minecraft.fpsString);
            return;
        }
        final int framerateLimit = minecraft.options.framerateLimit;
        final Monitor monitor = minecraft.getWindow().findBestMonitor();
        // 26.4 names the swap chain's present mode; on OpenGL VSync is FIFO and no VSync is
        // immediate.
        displayer.addPriorityLine(
                String.format(
                        Locale.ROOT,
                        "%d fps T: %s%s @%sHz",
                        Minecraft.fps,
                        framerateLimit == (int) Option.FRAMERATE_LIMIT.getMaxValue()
                                ? "inf"
                                : String.valueOf(framerateLimit),
                        minecraft.options.enableVsync ? " (fifo)" : " (immediate)",
                        monitor == null
                                ? "0"
                                : String.valueOf(monitor.getCurrentMode().getRefreshRate())));
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
