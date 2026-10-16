package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * What the {@link InfoParity#VANILLA} layout takes from vanilla 1.16.1's own F3 screen, implemented
 * on {@code DebugScreenOverlay} by a mixin: its chunk cache, so the layout and vanilla's text (its
 * fallback) read the very same chunks, and the lines other mods add to its two text columns.
 */
public interface VanillaOverlay {
    /** Vanilla's position check: a different chunk position than last time empties the cache. */
    void debughudbackport$moveTo(@Nullable ChunkPos pos);

    @Nullable
    LevelChunk debughudbackport$clientChunk();

    @Nullable
    LevelChunk debughudbackport$serverChunk();

    /**
     * Runs vanilla's two draw methods without drawing, so that whatever other mods change in them
     * (an extra line in either column, a different statistics string) is what the lists hold, and
     * returns the lines of both lists that none of the entries accounts for ({@link VanillaLines}),
     * left column first. Null when a list could not be taken, in which case the layout leaves the
     * screen to vanilla's text.
     */
    @Nullable
    List<String> debughudbackport$unaccountedLines(PoseStack poseStack);
}
