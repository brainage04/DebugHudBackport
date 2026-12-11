package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryChunkSourceStats implements IDebugScreenEntry {
    private static final Pattern CLIENT_STATISTICS =
            Pattern.compile("^Client Chunk Cache: (\\d+), (\\d+)$");
    private static final Pattern SERVER_STATISTICS = Pattern.compile("^ServerChunkCache: (\\d+)$");

    private final EnumInfoParity parity;

    public DebugEntryChunkSourceStats(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            if (displayer.vanillaShows(EnumLine.CLIENT_CHUNK_CACHE)) {
                // The string vanilla's F3 prints for the client chunk cache, so that a mod that
                // changes it shows through.
                final String statistics = level.gatherChunkSourceStats();
                final Matcher matcher = CLIENT_STATISTICS.matcher(statistics);
                if (matcher.matches()) {
                    final String max = matcher.group(1);
                    final String loaded = matcher.group(2);
                    displayer.addFactToGroup(
                            DebugGroups.PERFORMANCE_IMPACTORS,
                            "Client Chunks",
                            fact ->
                                    fact.value(Integer.parseInt(loaded))
                                            .text(" loaded (")
                                            .value(Integer.parseInt(max))
                                            .text(" max)"));
                } else {
                    displayer.addToGroup(DebugGroups.PERFORMANCE_IMPACTORS, statistics);
                }
            }
            if (displayer.vanillaShows(EnumLine.ENTITY_STATISTICS)) {
                final int entities = level.getEntityCount();
                displayer.addFactToGroup(
                        DebugGroups.PERFORMANCE_IMPACTORS,
                        "Client Entities",
                        fact -> fact.value(entities));
            }
        }

        if (serverOrClientLevel instanceof ServerLevel) {
            final ServerLevel serverLevel = (ServerLevel) serverOrClientLevel;
            if (this.parity == EnumInfoParity.MODERN) {
                final int loaded = serverLevel.getChunkSource().getLoadedChunksCount();
                final int entities = serverLevel.entitiesById.size();
                // 26.4 styles " loaded" as a value too (white), unlike the client line's filler
                // text.
                displayer.addFactToGroup(
                        DebugGroups.PERFORMANCE_IMPACTORS,
                        "Server Chunks",
                        fact -> fact.value(loaded).value(" loaded"));
                displayer.addFactToGroup(
                        DebugGroups.PERFORMANCE_IMPACTORS,
                        "Server Entities",
                        fact -> fact.value(entities));
            } else if (!Minecraft.getInstance().showOnlyReducedInfo()
                    && displayer.vanillaShows(EnumLine.SERVER_CHUNK_CACHE)) {
                final String statistics = serverLevel.gatherChunkSourceStats();
                final Matcher matcher = SERVER_STATISTICS.matcher(statistics);
                if (matcher.matches()) {
                    final String loaded = matcher.group(1);
                    displayer.addFactToGroup(
                            DebugGroups.PERFORMANCE_IMPACTORS,
                            "Server Chunks",
                            fact -> fact.value(Integer.parseInt(loaded)).value(" loaded"));
                } else {
                    displayer.addToGroup(DebugGroups.PERFORMANCE_IMPACTORS, statistics);
                }
            }
        }
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
