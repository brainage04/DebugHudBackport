package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.platform.Monitor;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Option;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryFps implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Minecraft minecraft = Minecraft.getInstance();
        int framerateLimit = minecraft.options.framerateLimit;
        Monitor monitor = minecraft.getWindow().findBestMonitor();
        // 26.4 names the swap chain's present mode; on OpenGL VSync is FIFO and no VSync is immediate.
        displayer.addPriorityLine(String.format(
                Locale.ROOT,
                "%d fps T: %s%s @%sHz",
                Minecraft.fps,
                framerateLimit == (int) Option.FRAMERATE_LIMIT.getMaxValue() ? "inf" : String.valueOf(framerateLimit),
                minecraft.options.enableVsync ? " (fifo)" : " (immediate)",
                monitor == null ? "0" : String.valueOf(monitor.getCurrentMode().getRefreshRate())));
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
