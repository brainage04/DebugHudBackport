package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugEntryCategory;
import io.github.brainage04.debughudbackport.debug.DebugGroup;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryRenderer implements DebugScreenEntry {
    /** Not one of 26.4's groups: where renderers say that another mod stops them. */
    private static final DebugGroup NOTICES = DebugGroup.titled("Renderer Notices").withAccentColor(0xFF5555).build();

    private final String name;
    private final Supplier<String> unavailableReason;

    public DebugEntryRenderer(String name, Supplier<String> unavailableReason) {
        this.name = name;
        this.unavailableReason = unavailableReason;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        String reason = unavailableReason.get();
        if (reason != null) {
            displayer.addToGroup(NOTICES, name + ": " + reason);
        }
    }

    @Override
    public DebugEntryCategory category() {
        return DebugEntryCategory.RENDERER;
    }
}
