package io.github.brainage04.debughudbackport.debug.render;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import org.jetbrains.annotations.Nullable;

final class RenderedSections {

    private static final boolean SODIUM =
            FabricLoader.getInstance().isModLoaded(SodiumMixinPlugin.SODIUM_ID);

    private RenderedSections() {}

    @FunctionalInterface
    interface IFaceVisibility {
        boolean canSee(Direction from, Direction to);
    }

    interface IVisitor {
        void visit(
                BlockPos origin,
                @Nullable Direction sourceDirection,
                int step,
                boolean hasRenderableLayers,
                @Nullable IFaceVisibility visibility);
    }

    static void forEach(final IVisitor visitor) {
        if (SODIUM) {
            SodiumSections.forEach(visitor);
            return;
        }
        for (LevelRenderer.RenderChunkInfo info :
                Minecraft.getInstance().levelRenderer.renderChunks) {
            final ChunkRenderDispatcher.CompiledChunk compiled = info.chunk.getCompiledChunk();
            visitor.visit(
                    info.chunk.getOrigin(),
                    info.sourceDirection,
                    info.step,
                    !compiled.hasNoRenderableLayers(),
                    compiled::facesCanSeeEachother);
        }
    }
}
