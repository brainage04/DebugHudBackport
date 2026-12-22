package io.github.brainage04.debughudbackport.mixin.sodium;

import me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphCuller;
import me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphIterationQueue;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ChunkGraphCuller.class, remap = false)
public interface IChunkGraphCullerAccessor {
    @Accessor("visible")
    ChunkGraphIterationQueue debughudbackport$visible();
}
