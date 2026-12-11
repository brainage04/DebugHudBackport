package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * Reads the numbers from {@code LevelRenderer.getChunkStatistics()}, the string vanilla's F3 prints
 * on its {@code C:} line, rather than from the fields behind it: a renderer mod that replaces the
 * chunk renderer (Sodium) overrides that method, and its totals are the ones vanilla's F3 shows
 * with the mod. A string of another shape is shown as it is.
 */
public final class DebugEntryChunkRenderStats implements IDebugScreenEntry {

    private static final int SMART_CULL_GROUP = 3;

    /**
     * Vanilla's {@code C: rendered/total [(s) ]D: distance, pC: n, pU: n, aB: n}; the part from
     * {@code D:} on is missing from a replacement's string, and its tail reads {@code null} until
     * the chunk dispatcher exists.
     */
    private static final Pattern STATISTICS =
            Pattern.compile(
                    "^C: (\\d+)/(\\d+)(?: (\\(s\\)))?(?: D: (\\d+), (?:null|pC: (\\d+), pU: (\\d+), aB: (\\d+)))?$");

    private final EnumInfoParity parity;

    public DebugEntryChunkRenderStats(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        if (!displayer.vanillaShows(EnumLine.CHUNK_STATISTICS)) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.levelRenderer.viewArea == null) {
            return;
        }
        final String statistics = minecraft.levelRenderer.getChunkStatistics();
        final Matcher matcher = STATISTICS.matcher(statistics);
        if (!matcher.matches()) {
            displayer.addToGroup(DebugGroups.CHUNK_RENDERING, statistics);
            return;
        }
        final String rendered = matcher.group(1);
        final String total = matcher.group(2);
        final boolean smartCull =
                this.parity == EnumInfoParity.VANILLA && matcher.group(SMART_CULL_GROUP) != null;
        displayer.addFactToGroup(
                DebugGroups.CHUNK_RENDERING,
                "Chunk Sections",
                fact -> {
                    fact.value(Integer.parseInt(rendered))
                            .text(" / ")
                            .value(Integer.parseInt(total));
                    if (smartCull) {
                        fact.text(" ").value("(s)");
                    }
                });
        final String viewDistance = matcher.group(4);
        if (viewDistance != null) {
            displayer.addFactToGroup(
                    DebugGroups.CHUNK_RENDERING,
                    "View Distance",
                    fact -> fact.value(Integer.parseInt(viewDistance)));
        }
        final String queued = matcher.group(5);
        if (queued != null) {
            displayer.addFactToGroup(
                    DebugGroups.CHUNK_RENDERING,
                    "Queued",
                    fact -> fact.value(Integer.parseInt(queued)));
            if (this.parity == EnumInfoParity.VANILLA) {
                final String uploads = matcher.group(6);
                displayer.addFactToGroup(
                        DebugGroups.CHUNK_RENDERING,
                        "Uploads",
                        fact -> fact.value(Integer.parseInt(uploads)));
            }
            final String availableBuffers = matcher.group(7);
            displayer.addFactToGroup(
                    DebugGroups.CHUNK_RENDERING,
                    "Avail Buffers",
                    fact -> fact.value(Integer.parseInt(availableBuffers)));
        }
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
