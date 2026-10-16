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

public final class DebugEntryEntityRenderStats implements DebugScreenEntry {
    /** Vanilla's {@code E: rendered/total, B: culled}. */
    private static final Pattern STATISTICS = Pattern.compile("^E: (\\d+)/(\\d+), B: (\\d+)$");

    private final InfoParity parity;

    /** {@link InfoParity#VANILLA} adds 1.16.1's culled entity count ({@code B:} on its {@code E:} line). */
    public DebugEntryEntityRenderStats(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        if (!displayer.vanillaShows(Line.ENTITY_STATISTICS)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        // The string vanilla's F3 prints on its E: line, so a mod that changes the counting shows through.
        String statistics = minecraft.levelRenderer.getEntityStatistics();
        Matcher matcher = STATISTICS.matcher(statistics);
        if (!matcher.matches()) {
            displayer.addToGroup(DebugGroups.MISC, statistics);
            return;
        }
        int rendered = Integer.parseInt(matcher.group(1));
        int total = Integer.parseInt(matcher.group(2));
        displayer.addFactToGroup(DebugGroups.MISC, "Entities", fact -> fact.value(rendered).text(" / ").value(total));
        if (parity == InfoParity.VANILLA) {
            int culled = Integer.parseInt(matcher.group(3));
            displayer.addFactToGroup(DebugGroups.MISC, "Culled Entities", fact -> fact.value(culled));
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
