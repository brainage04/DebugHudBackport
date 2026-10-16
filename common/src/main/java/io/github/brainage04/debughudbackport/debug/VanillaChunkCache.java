package io.github.brainage04.debughudbackport.debug;

import javax.annotation.Nullable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * Vanilla 1.16.1's own F3 chunk cache, implemented on {@code DebugScreenOverlay} by a mixin, so the
 * {@link InfoParity#VANILLA} layout and vanilla's text (its fallback) read the very same chunks.
 */
public interface VanillaChunkCache {
    /** Vanilla's position check: a different chunk position than last time empties the cache. */
    void debughudbackport$moveTo(@Nullable ChunkPos pos);

    @Nullable
    LevelChunk debughudbackport$clientChunk();

    @Nullable
    LevelChunk debughudbackport$serverChunk();
}
