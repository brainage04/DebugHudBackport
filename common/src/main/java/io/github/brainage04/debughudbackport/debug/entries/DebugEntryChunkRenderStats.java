package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Reads the numbers from {@code LevelRenderer.getChunkStatistics()}, the string vanilla's F3
 * prints on its {@code C:} line, rather than from the fields behind it: a renderer mod that
 * replaces the chunk renderer (Sodium) overrides that method, and its totals are the ones vanilla's
 * F3 shows with the mod. A string of another shape is shown as it is.
 */
public final class DebugEntryChunkRenderStats implements DebugScreenEntry {
    /**
     * Vanilla's {@code C: rendered/total [(s) ]D: distance, pC: n, pU: n, aB: n}; the part from
     * {@code D:} on is missing from a replacement's string, and its tail reads {@code null}
     * until the chunk dispatcher exists.
     */
    private static final Pattern STATISTICS = Pattern.compile(
            "^C: (\\d+)/(\\d+)(?: (\\(s\\)))?(?: D: (\\d+), (?:null|pC: (\\d+), pU: (\\d+), aB: (\\d+)))?$");

    private final InfoParity parity;

    /**
     * {@link InfoParity#VANILLA} adds what 1.16.1's {@code C:} line also shows: the smart-cull
     * marker {@code (s)} and the pending upload count ({@code pU}).
     */
    public DebugEntryChunkRenderStats(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        if (!displayer.vanillaShows(Line.CHUNK_STATISTICS)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.levelRenderer.viewArea == null) {
            return;
        }
        String statistics = minecraft.levelRenderer.getChunkStatistics();
        Matcher matcher = STATISTICS.matcher(statistics);
        if (!matcher.matches()) {
            displayer.addToGroup(DebugGroups.CHUNK_RENDERING, statistics);
            return;
        }
        String rendered = matcher.group(1);
        String total = matcher.group(2);
        boolean smartCull = parity == InfoParity.VANILLA && matcher.group(3) != null;
        displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Chunk Sections", fact -> {
            fact.value(Integer.parseInt(rendered)).text(" / ").value(Integer.parseInt(total));
            if (smartCull) {
                fact.text(" ").value("(s)");
            }
        });
        String viewDistance = matcher.group(4);
        if (viewDistance != null) {
            displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "View Distance", fact -> fact.value(Integer.parseInt(viewDistance)));
        }
        String queued = matcher.group(5);
        if (queued != null) {
            displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Queued", fact -> fact.value(Integer.parseInt(queued)));
            if (parity == InfoParity.VANILLA) {
                String uploads = matcher.group(6);
                displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Uploads", fact -> fact.value(Integer.parseInt(uploads)));
            }
            String availableBuffers = matcher.group(7);
            displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Avail Buffers", fact -> fact.value(Integer.parseInt(availableBuffers)));
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
