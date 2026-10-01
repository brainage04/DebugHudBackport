package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Client and integrated-server chunk counts. {@link InfoParity#VANILLA} leaves out the server's
 * entity count, and the server line when debug info is reduced, as 1.16.1's F3 does.
 */
public final class DebugEntryChunkSourceStats implements DebugScreenEntry {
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
            ClientChunkCache chunkSource = level.getChunkSource();
            int loaded = chunkSource.getLoadedChunksCount();
            int max = chunkSource.storage.chunks.length();
            int entities = level.getEntityCount();
            displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Client Chunks", fact -> fact.value(loaded)
                    .text(" loaded (")
                    .value(max)
                    .text(" max)"));
            displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Client Entities", fact -> fact.value(entities));
        }

        if (serverOrClientLevel instanceof ServerLevel) {
            ServerLevel serverLevel = (ServerLevel) serverOrClientLevel;
            if (parity == InfoParity.MODERN) {
                int loaded = serverLevel.getChunkSource().getLoadedChunksCount();
                int entities = serverLevel.entitiesById.size();
                // 26.4 styles " loaded" as a value too (white), unlike the client line's filler text.
                displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Server Chunks", fact -> fact.value(loaded).value(" loaded"));
                displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Server Entities", fact -> fact.value(entities));
            } else if (!Minecraft.getInstance().showOnlyReducedInfo()) {
                int loaded = serverLevel.getChunkSource().getLoadedChunksCount();
                displayer.addFactToGroup(DebugGroups.PERFORMANCE_IMPACTORS, "Server Chunks", fact -> fact.value(loaded).value(" loaded"));
            }
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
