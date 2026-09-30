package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryChunkRenderStats implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        LevelRenderer renderer = Minecraft.getInstance().levelRenderer;
        if (renderer.viewArea == null) {
            return;
        }
        int rendered = renderer.countRenderedChunks();
        int total = renderer.viewArea.chunks.length;
        displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Chunk Sections", fact -> fact.value(rendered)
                .text(" / ")
                .value(total));
        int viewDistance = renderer.lastViewDistance;
        displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "View Distance", fact -> fact.value(viewDistance));
        ChunkRenderDispatcher dispatcher = renderer.chunkRenderDispatcher;
        if (dispatcher != null) {
            int queued = dispatcher.toBatchCount;
            int availableBuffers = dispatcher.freeBufferCount;
            displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Queued", fact -> fact.value(queued));
            displayer.addFactToGroup(DebugGroups.CHUNK_RENDERING, "Avail Buffers", fact -> fact.value(availableBuffers));
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
