package io.github.brainage04.debughudbackport.speedrun;

import io.github.brainage04.debughudbackport.debug.DebugEntryCategory;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * An entry that shows what some of vanilla's F3 lines print, left out when none of those lines is
 * in vanilla's lists: a mod removed them, and vanilla's own F3 then does not show the information.
 */
final class LineGatedEntry implements DebugScreenEntry {
    private final DebugScreenEntry entry;
    private final Line[] lines;

    LineGatedEntry(DebugScreenEntry entry, Line... lines) {
        this.entry = entry;
        this.lines = lines;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        if (displayer.vanillaShows(lines)) {
            entry.display(displayer, serverOrClientLevel, clientChunk, serverChunk);
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return entry.isAllowed(reducedDebugInfo);
    }

    @Override
    public DebugEntryCategory category() {
        return entry.category();
    }
}
