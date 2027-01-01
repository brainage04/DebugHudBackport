package io.github.brainage04.debughudbackport.debug;

import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public interface IDebugScreenEntry {
    void display(
            IDebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk);

    default boolean isAllowed(boolean reducedDebugInfo) {
        return !reducedDebugInfo;
    }

    default EnumDebugEntryCategory category() {
        return EnumDebugEntryCategory.SCREEN_TEXT;
    }
}
