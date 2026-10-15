package io.github.brainage04.debughudbackport.debug;

import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** One toggleable piece of debug information. */
public interface DebugScreenEntry {
    /**
     * @param serverOrClientLevel the integrated server's level for the player's dimension when
     *     there is one, otherwise the client level
     */
    void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk);

    /** Whether the entry may be shown when the server or options reduce debug info. */
    default boolean isAllowed(boolean reducedDebugInfo) {
        return !reducedDebugInfo;
    }

    default DebugEntryCategory category() {
        return DebugEntryCategory.SCREEN_TEXT;
    }
}
