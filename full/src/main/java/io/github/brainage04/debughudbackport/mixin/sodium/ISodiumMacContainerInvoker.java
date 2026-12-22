package io.github.brainage04.debughudbackport.mixin.sodium;

import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderContainer;
import net.minecraft.core.Direction;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

/** Methods that only Sodium Mac's {@link ChunkRenderContainer} has. */
@Mixin(value = ChunkRenderContainer.class, remap = false)
public interface ISodiumMacContainerInvoker {
    @Invoker("getDirection")
    Direction debughudbackport$getDirection();

    @Invoker("isVisibleThrough")
    boolean debughudbackport$isVisibleThrough(Direction from, Direction to);
}
