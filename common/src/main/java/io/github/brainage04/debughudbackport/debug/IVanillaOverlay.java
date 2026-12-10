package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import org.jetbrains.annotations.Nullable;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;

public interface IVanillaOverlay {
    /** Vanilla's position check: a different chunk position than last time empties the cache. */
    void debughudbackport$moveTo(@Nullable ChunkPos pos);

    @Nullable
    LevelChunk debughudbackport$clientChunk();

    @Nullable
    LevelChunk debughudbackport$serverChunk();

    @Nullable
    VanillaLines.Result debughudbackport$vanillaLines(PoseStack poseStack);
}
