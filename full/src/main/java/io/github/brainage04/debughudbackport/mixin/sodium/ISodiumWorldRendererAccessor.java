package io.github.brainage04.debughudbackport.mixin.sodium;

import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(value = SodiumWorldRenderer.class, remap = false)
public interface ISodiumWorldRendererAccessor {
    @Accessor("chunkRenderManager")
    ChunkRenderManager<?> debughudbackport$chunkRenderManager();
}
