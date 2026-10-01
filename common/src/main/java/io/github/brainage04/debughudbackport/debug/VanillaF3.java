package io.github.brainage04.debughudbackport.debug;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * The conditions and fallbacks of vanilla 1.16.1's {@code DebugScreenOverlay.getGameInformation},
 * for entries in {@link InfoParity#VANILLA} mode.
 */
public final class VanillaF3 {
    private VanillaF3() {}

    /**
     * Whether vanilla shows the per-block lines (light, heightmaps, biome, local difficulty and
     * day): the camera's chunk is loaded on the client and is not the empty placeholder.
     * Otherwise vanilla shows "Outside of world..." or "Waiting for chunk..." instead.
     */
    public static boolean showsBlockLines(ClientLevel level, BlockPos pos, @Nullable LevelChunk clientChunk) {
        return level.hasChunkAt(pos) && clientChunk != null && !clientChunk.isEmpty();
    }

    /**
     * Vanilla's "server chunk": the integrated server's chunk once it has loaded, or the client
     * chunk when there is no integrated server (multiplayer).
     */
    @Nullable
    public static LevelChunk serverChunk(@Nullable LevelChunk clientChunk, @Nullable LevelChunk serverChunk) {
        if (serverChunk == null && Minecraft.getInstance().getSingleplayerServer() == null) {
            return clientChunk;
        }
        return serverChunk;
    }
}
