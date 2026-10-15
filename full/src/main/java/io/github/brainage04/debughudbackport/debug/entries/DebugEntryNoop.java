package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugEntryCategory;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** A debug renderer's entry: it adds no text, it only switches its renderer on and off. */
public final class DebugEntryNoop implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {}

    @Override
    public DebugEntryCategory category() {
        return DebugEntryCategory.RENDERER;
    }
}
