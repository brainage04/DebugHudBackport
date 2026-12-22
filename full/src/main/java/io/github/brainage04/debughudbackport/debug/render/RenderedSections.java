package io.github.brainage04.debughudbackport.debug.render;

import io.github.brainage04.debughudbackport.DebugHudBackport;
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
    private static boolean sodiumReadable = true;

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

    @Nullable
    static String unavailableReason() {
        return sodiumReadable ? null : "Sodium's section graph could not be read";
    }

    private static void forEachInSodium(final IVisitor visitor) {
        if (!sodiumReadable) {
            return;
        }
        try {
            SodiumSections.forEach(visitor);
        } catch (RuntimeException | LinkageError e) {
            DebugHudBackport.LOGGER.warn(
                    "Sodium's render section graph cannot be read; the section renderers are unavailable",
                    e);
            sodiumReadable = false;
        }
    }

    static void forEach(final IVisitor visitor) {
        if (SODIUM) {
            forEachInSodium(visitor);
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
