package io.github.brainage04.debughudbackport.debug.render;

import io.github.brainage04.debughudbackport.DebugHudBackport;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import javax.annotation.Nullable;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;

/**
 * The render sections the level renderer drew this frame, for the octree, section path and section
 * visibility renderers. 1.16.1's {@code LevelRenderer.renderChunks} holds them, with the direction
 * each was reached from and the step; Sodium replaces that graph with its own, which is read
 * through its public methods (by reflection, since the mod has no dependency on Sodium) and has
 * no record of the path, so the section path renderer is unavailable with it.
 */
final class RenderedSections {
    private static final boolean SODIUM = FabricLoader.getInstance().isModLoaded("sodium");
    /** 1.16.1's worlds are 16 sections tall. */
    private static final int SECTIONS_HIGH = 16;

    private RenderedSections() {}

    @FunctionalInterface
    interface FaceVisibility {
        /** Whether a face of the section can be seen through from another. */
        boolean canSee(Direction from, Direction to);
    }

    interface Visitor {
        /**
         * @param sourceDirection the direction the path to this section came from; null at the
         *     camera's section, and always null when {@link #showsPaths()} is false
         * @param step how many sections along the path
         * @param hasRenderableLayers whether the section has any geometry to draw
         * @param visibility its face to face visibility, null when unknown
         */
        void visit(BlockPos origin, @Nullable Direction sourceDirection, int step, boolean hasRenderableLayers, @Nullable FaceVisibility visibility);
    }

    /** Whether the sections carry the path they were reached by. */
    static boolean showsPaths() {
        return !SODIUM;
    }

    /** Why the sections cannot be listed (their section graph is not readable), or null when they can. */
    @Nullable
    static String unavailableReason() {
        if (SODIUM && !SodiumGraph.available) {
            return "Sodium's section graph could not be read";
        }
        return null;
    }

    /** Why the section path renderer has nothing to draw, or null when it has. */
    @Nullable
    static String pathsUnavailableReason() {
        String reason = unavailableReason();
        if (reason != null) {
            return reason;
        }
        return SODIUM ? "Sodium keeps no record of the path through the sections" : null;
    }

    static void forEach(Visitor visitor) {
        if (SODIUM) {
            if (SodiumGraph.available) {
                SodiumGraph.forEach(visitor);
            }
            return;
        }
        for (LevelRenderer.RenderChunkInfo info : Minecraft.getInstance().levelRenderer.renderChunks) {
            ChunkRenderDispatcher.CompiledChunk compiled = info.chunk.getCompiledChunk();
            visitor.visit(info.chunk.getOrigin(), info.sourceDirection, info.step, !compiled.hasNoRenderableLayers(), compiled::facesCanSeeEachother);
        }
    }

    /** Sodium 2.x's {@code SodiumWorldRenderer} → {@code ChunkRenderManager}, by reflection. */
    private static final class SodiumGraph {
        /** False when the classes are not as expected, or once a call into them has failed. */
        static boolean available;
        private static Method getInstance;
        private static Field renderManager;
        private static Method isChunkVisible;
        private static Method getRender;
        private static Method getData;
        private static Method isEmpty;
        private static Method getOcclusionData;

        static {
            try {
                Class<?> worldRenderer = Class.forName("me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer");
                Class<?> manager = Class.forName("me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderManager");
                Class<?> container = Class.forName("me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderContainer");
                Class<?> data = Class.forName("me.jellysquid.mods.sodium.client.render.chunk.data.ChunkRenderData");
                getInstance = worldRenderer.getMethod("getInstance");
                renderManager = worldRenderer.getDeclaredField("chunkRenderManager");
                renderManager.setAccessible(true);
                isChunkVisible = manager.getMethod("isChunkVisible", int.class, int.class, int.class);
                getRender = manager.getMethod("getRender", int.class, int.class, int.class);
                getData = container.getMethod("getData");
                isEmpty = data.getMethod("isEmpty");
                getOcclusionData = data.getMethod("getOcclusionData");
                available = true;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                DebugHudBackport.LOGGER.warn("Sodium's render section graph cannot be read; the section renderers are unavailable with it", e);
                available = false;
            }
        }

        /** Every section within the render distance that Sodium's last graph update reached. */
        static void forEach(Visitor visitor) {
            Minecraft minecraft = Minecraft.getInstance();
            try {
                Object manager = renderManager.get(getInstance.invoke(null));
                if (manager == null) {
                    return;
                }
                BlockPos camera = minecraft.gameRenderer.getMainCamera().getBlockPosition();
                int distance = minecraft.options.renderDistance;
                for (int x = (camera.getX() >> 4) - distance; x <= (camera.getX() >> 4) + distance; x++) {
                    for (int z = (camera.getZ() >> 4) - distance; z <= (camera.getZ() >> 4) + distance; z++) {
                        for (int y = 0; y < SECTIONS_HIGH; y++) {
                            if (!(Boolean) isChunkVisible.invoke(manager, x, y, z)) {
                                continue;
                            }
                            Object container = getRender.invoke(manager, x, y, z);
                            if (container == null) {
                                continue;
                            }
                            Object data = getData.invoke(container);
                            VisibilitySet visibility = (VisibilitySet) getOcclusionData.invoke(data);
                            visitor.visit(new BlockPos(x << 4, y << 4, z << 4), null, 0, !(Boolean) isEmpty.invoke(data),
                                    visibility == null ? null : visibility::visibilityBetween);
                        }
                    }
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                DebugHudBackport.LOGGER.warn("Sodium's render section graph can no longer be read; the section renderers are unavailable", e);
                available = false;
            }
        }
    }
}
