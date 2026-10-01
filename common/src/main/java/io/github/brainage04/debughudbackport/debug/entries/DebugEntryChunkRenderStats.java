package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryChunkRenderStats implements DebugScreenEntry {
    private final InfoParity parity;

    /**
     * {@link InfoParity#VANILLA} adds what 1.16.1's {@code C:} line also shows: the smart-cull
     * marker {@code (s)} and the pending upload count ({@code pU}).
     */
    public DebugEntryChunkRenderStats(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Minecraft minecraft = Minecraft.getInstance();
        LevelRenderer renderer = minecraft.levelRenderer;
        if (renderer.viewArea == null) {
            return;
        }
        int rendered = renderer.countRenderedChunks();
        int total = renderer.viewArea.chunks.length;
        boolean smartCull = parity == InfoParity.VANILLA && minecraft.smartCull;
        displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Chunk Sections", fact -> {
            fact.value(rendered).text(" / ").value(total);
            if (smartCull) {
                fact.text(" ").value("(s)");
            }
        });
        int viewDistance = renderer.lastViewDistance;
        displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "View Distance", fact -> fact.value(viewDistance));
        ChunkRenderDispatcher dispatcher = renderer.chunkRenderDispatcher;
        if (dispatcher != null) {
            int queued = dispatcher.toBatchCount;
            int availableBuffers = dispatcher.freeBufferCount;
            displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Queued", fact -> fact.value(queued));
            if (parity == InfoParity.VANILLA) {
                int uploads = dispatcher.toUpload.size();
                displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Uploads", fact -> fact.value(uploads));
            }
            displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Avail Buffers", fact -> fact.value(availableBuffers));
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
