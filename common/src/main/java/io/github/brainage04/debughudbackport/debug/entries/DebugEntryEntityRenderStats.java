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

public final class DebugEntryEntityRenderStats implements IDebugScreenEntry {
    private static final Pattern STATISTICS = Pattern.compile("^E: (\\d+)/(\\d+), B: (\\d+)$");

    private final EnumInfoParity parity;

    public DebugEntryEntityRenderStats(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        if (!displayer.vanillaShows(EnumLine.ENTITY_STATISTICS)) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        // The string vanilla's F3 prints on its E: line, so a mod that changes the counting shows
        // through.
        final String statistics = minecraft.levelRenderer.getEntityStatistics();
        final Matcher matcher = STATISTICS.matcher(statistics);
        if (!matcher.matches()) {
            displayer.addToGroup(DebugGroups.MISC, statistics);
            return;
        }
        final int rendered = Integer.parseInt(matcher.group(1));
        final int total = Integer.parseInt(matcher.group(2));
        displayer.addFactToGroup(
                DebugGroups.MISC,
                "Entities",
                fact -> fact.value(rendered).text(" / ").value(total));
        if (this.parity == EnumInfoParity.VANILLA) {
            final int culled = Integer.parseInt(matcher.group(3));
            displayer.addFactToGroup(
                    DebugGroups.MISC, "Culled Entities", fact -> fact.value(culled));
        }
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
