package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import io.github.brainage04.debughudbackport.debug.VanillaChunkCache;
import java.util.Objects;
import javax.annotation.Nullable;
import net.minecraft.client.gui.components.DebugScreenOverlay;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.chunk.LevelChunk;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Replaces the two text columns of the 1.16.1 debug screen with the grouped layout. The fps/tps
 * charts that {@code DebugScreenOverlay.render} draws afterwards are left alone. When the renderer
 * leaves the screen to vanilla (the speedrun edition, when its groups would not fit), vanilla's
 * own columns are drawn instead; both read vanilla's chunk cache ({@link VanillaChunkCache}).
 */
@Mixin(DebugScreenOverlay.class)
public abstract class DebugScreenOverlayMixin implements VanillaChunkCache {
    @Shadow
    @Nullable
    private ChunkPos lastPos;

    @Unique
    private boolean debughudbackport$drewGroups;

    @Shadow
    public abstract void clearChunkCache();

    @Shadow
    @Nullable
    private LevelChunk getClientChunk() {
        throw new AssertionError();
    }

    @Shadow
    @Nullable
    private LevelChunk getServerChunk() {
        throw new AssertionError();
    }

    @Override
    public void debughudbackport$moveTo(@Nullable ChunkPos pos) {
        if (!Objects.equals(lastPos, pos)) {
            lastPos = pos;
            clearChunkCache();
        }
    }

    @Override
    @Nullable
    public LevelChunk debughudbackport$clientChunk() {
        return lastPos == null ? null : getClientChunk();
    }

    @Override
    @Nullable
    public LevelChunk debughudbackport$serverChunk() {
        return lastPos == null ? null : getServerChunk();
    }

    @Inject(method = "drawGameInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$renderGroups(PoseStack poseStack, CallbackInfo ci) {
        debughudbackport$drewGroups = DebugHudBackport.renderer().render(poseStack, this);
        if (debughudbackport$drewGroups) {
            ci.cancel();
        }
    }

    @Inject(method = "drawSystemInformation", at = @At("HEAD"), cancellable = true)
    private void debughudbackport$skipSystemInformation(PoseStack poseStack, CallbackInfo ci) {
        if (debughudbackport$drewGroups) {
            ci.cancel();
        }
    }
}
