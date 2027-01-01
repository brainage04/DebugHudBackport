package io.github.brainage04.debughudbackport.mixin;

import io.github.brainage04.debughudbackport.debug.render.HeightMapRenderer;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.world.level.chunk.ChunkBiomeContainer;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(LevelChunk.class)
public abstract class LevelChunkMixin {
    @Inject(method = "replaceWithPacketData", at = @At("TAIL"))
    private void debughudbackport$heightmapStale(
            @Nullable final ChunkBiomeContainer biomes,
            final FriendlyByteBuf buffer,
            final CompoundTag heightmaps,
            final int sectionMask,
            final CallbackInfo ci) {
        HeightMapRenderer.chunkReplaced((LevelChunk) (Object) this);
    }
}
