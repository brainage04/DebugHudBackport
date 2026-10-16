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
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Client and integrated-server chunk counts. {@link InfoParity#VANILLA} leaves out the server's
 * entity count, and the server line when debug info is reduced, as 1.16.1's F3 does. Each fact
 * comes from the vanilla line that carries it: the chunk cache lines, and the entity total that
 * vanilla prints on its {@code E:} line.
 */
public final class DebugEntryChunkSourceStats implements DebugScreenEntry {
    /** Vanilla's {@code Client Chunk Cache: capacity, loaded}. */
    private static final Pattern CLIENT_STATISTICS = Pattern.compile("^Client Chunk Cache: (\\d+), (\\d+)$");
    /** Vanilla's {@code ServerChunkCache: loaded}. */
    private static final Pattern SERVER_STATISTICS = Pattern.compile("^ServerChunkCache: (\\d+)$");

    private final InfoParity parity;

    public DebugEntryChunkSourceStats(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        ClientLevel level = Minecraft.getInstance().level;
        if (level != null) {
            if (displayer.vanillaShows(Line.CLIENT_CHUNK_CACHE)) {
                // The string vanilla's F3 prints for the client chunk cache, so that a mod that changes it shows through.
                String statistics = level.gatherChunkSourceStats();
                Matcher matcher = CLIENT_STATISTICS.matcher(statistics);
                if (matcher.matches()) {
                    String max = matcher.group(1);
                    String loaded = matcher.group(2);
                    displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Client Chunks", fact -> fact.value(Integer.parseInt(loaded))
                            .text(" loaded (")
                            .value(Integer.parseInt(max))
                            .text(" max)"));
                } else {
                    displayer.addToGroup(DebugGroups.PERFORMANCE_IMPACTORS, statistics);
                }
            }
            if (displayer.vanillaShows(Line.ENTITY_STATISTICS)) {
                int entities = level.getEntityCount();
                displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Client Entities", fact -> fact.value(entities));
            }
        }

        if (serverOrClientLevel instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel) serverOrClientLevel;
            if (parity == InfoParity.MODERN) {
                int loaded = serverLevel.getChunkSource().getLoadedChunksCount();
                int entities = serverLevel.entitiesById.size();
                // 26.4 styles " loaded" as a value too (white), unlike the client line's filler text.
                displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Server Chunks", fact -> fact.value(loaded).value(" loaded"));
                displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Server Entities", fact -> fact.value(entities));
            } else if (!Minecraft.getInstance().showOnlyReducedInfo() && displayer.vanillaShows(Line.SERVER_CHUNK_CACHE)) {
                String statistics = serverLevel.gatherChunkSourceStats();
                Matcher matcher = SERVER_STATISTICS.matcher(statistics);
                if (matcher.matches()) {
                    String loaded = matcher.group(1);
                    displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Server Chunks", fact -> fact.value(Integer.parseInt(loaded)).value(" loaded"));
                } else {
                    displayer.addToGroup(DebugGroups.PERFORMANCE_IMPACTORS, statistics);
                }
            }
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
