package io.github.brainage04.debughudbackport.debug;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class VanillaF3 {
    private VanillaF3() {}

    /**
     * Whether vanilla shows the per-block lines (light, heightmaps, biome, local difficulty and
     * day): the camera's chunk is loaded on the client and the cached client chunk is not the empty
     * placeholder. Otherwise vanilla shows "Outside of world..." or "Waiting for chunk...".
     */
    public static boolean showsBlockLines(
            final ClientLevel level, final BlockPos pos, @Nullable final LevelChunk clientChunk) {
        return level.hasChunkAt(pos) && clientChunk != null && !clientChunk.isEmpty();
    }
}
