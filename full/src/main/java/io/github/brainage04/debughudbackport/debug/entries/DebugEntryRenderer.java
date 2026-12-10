package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroup;
import io.github.brainage04.debughudbackport.debug.EnumDebugEntryCategory;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import java.util.function.Supplier;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryRenderer implements IDebugScreenEntry {

    private static final int NOTICES_ACCENT = 0xFF5555;

    /** Not one of 26.4's groups: where renderers say that another mod stops them. */
    private static final DebugGroup NOTICES =
            DebugGroup.titled("Renderer Notices").withAccentColor(NOTICES_ACCENT).build();

    private final String name;
    private final Supplier<String> unavailableReason;

    public DebugEntryRenderer(final String name, final Supplier<String> unavailableReason) {
        this.name = name;
        this.unavailableReason = unavailableReason;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final String reason = this.unavailableReason.get();
        if (reason != null) {
            displayer.addToGroup(NOTICES, this.name + ": " + reason);
        }
    }

    @Override
    public EnumDebugEntryCategory category() {
        return EnumDebugEntryCategory.RENDERER;
    }
}
