package io.github.brainage04.debughudbackport.mixin.sodium;

import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderContainer;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Sodium 2.4.1, which this compiles against, does not have these methods. */
@Mixin(value = ChunkRenderContainer.class, remap = false)
public interface IChunkRenderContainerInvoker {
    @Invoker("getDirection")
    Direction debughudbackport$getDirection();

    @Invoker("isVisibleThrough")
    boolean debughudbackport$isVisibleThrough(Direction from, Direction to);
}
