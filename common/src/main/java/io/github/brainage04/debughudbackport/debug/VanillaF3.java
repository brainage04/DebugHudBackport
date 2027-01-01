package io.github.brainage04.debughudbackport.debug;

import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class VanillaF3 {
    private VanillaF3() {}

    public static boolean showsBlockLines(
            final ClientLevel level, final BlockPos pos, @Nullable final LevelChunk clientChunk) {
        return level.hasChunkAt(pos) && clientChunk != null && !clientChunk.isEmpty();
    }
}
