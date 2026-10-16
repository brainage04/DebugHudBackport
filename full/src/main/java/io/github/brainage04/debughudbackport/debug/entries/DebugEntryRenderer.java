package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugEntryCategory;
import io.github.brainage04.debughudbackport.debug.DebugGroup;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * The entry of a debug renderer that another mod can stop from drawing what 26.4's does. It adds
 * no text while the renderer works; otherwise it says on the debug screen why it does not.
 */
public final class DebugEntryRenderer implements DebugScreenEntry {
    /** Not one of 26.4's groups: where renderers say that another mod stops them. */
    private static final DebugGroup NOTICES = DebugGroup.titled("Renderer Notices").withAccentColor(0xFF5555).build();

    private final String name;
    private final Supplier<String> unavailableReason;

    /**
     * @param name the entry's id, as shown in the notice
     * @param unavailableReason what the renderer cannot do at the moment, or null when it can
     */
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
