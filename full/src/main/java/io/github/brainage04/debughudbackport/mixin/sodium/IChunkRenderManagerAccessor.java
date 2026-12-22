package io.github.brainage04.debughudbackport.mixin.sodium;

import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderManager;
import me.jellysquid.mods.sodium.client.render.chunk.cull.ChunkCuller;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = ChunkRenderManager.class, remap = false)
public interface IChunkRenderManagerAccessor {
    @Accessor("culler")
    ChunkCuller debughudbackport$culler();
}
