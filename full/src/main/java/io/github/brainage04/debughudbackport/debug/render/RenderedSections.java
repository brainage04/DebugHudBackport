package io.github.brainage04.debughudbackport.debug.render;

import io.github.brainage04.debughudbackport.DebugHudBackport;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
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
import net.minecraft.core.SectionPos;

/**
 * The render sections the level renderer drew this frame, for the octree, section path and section
 * visibility renderers. 1.16.1's {@code LevelRenderer.renderChunks} holds them, with the direction
 * each was reached from and the step; Sodium replaces that graph with its own. Sodium's breadth
 * first search keeps its visited sections in order with the direction each was reached from, which
 * is read by reflection (the mod has no dependency on Sodium): the path's steps follow from the
 * order. If only its public visibility query can be used (another Sodium version), the sections
 * come without paths.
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
         * @param sourceDirection the direction the path to this section came from (1.16.1's
         *     convention: the direction of the step that reached it, so the path leads back
         *     the other way); null at the camera's section
         * @param step how many sections along the path
         * @param hasRenderableLayers whether the section has any geometry to draw
         * @param visibility its face to face visibility, null when unknown
         */
        void visit(BlockPos origin, @Nullable Direction sourceDirection, int step, boolean hasRenderableLayers, @Nullable FaceVisibility visibility);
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
        return SODIUM && !SodiumGraph.hasPaths ? "the paths of this Sodium version's section search cannot be read" : null;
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

    /** Sodium 2.x's {@code SodiumWorldRenderer} to {@code ChunkRenderManager}, by reflection. */
    private static final class SodiumGraph {
        /** False when the classes are not as expected, or once a call into them has failed. */
        static boolean available;
        /** Whether the breadth first search's queue could be read, which holds the paths. */
        static boolean hasPaths;
        private static Method getInstance;
        private static Field renderManager;
        private static Method isChunkVisible;
        private static Method getRender;
        private static Method getData;
        private static Method isEmpty;
        private static Method getOcclusionData;
        private static Field culler;
        private static Field visibleQueue;
        private static Method queueSize;
        private static Method queueNode;
        private static Method queueDirection;
        private static Method nodeX;
        private static Method nodeY;
        private static Method nodeZ;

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
            if (available) {
                try {
                    Class<?> manager = Class.forName("me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderManager");
                    Class<?> graphCuller = Class.forName("me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphCuller");
                    Class<?> queue = Class.forName("me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphIterationQueue");
                    Class<?> node = Class.forName("me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphNode");
                    culler = manager.getDeclaredField("culler");
                    culler.setAccessible(true);
                    visibleQueue = graphCuller.getDeclaredField("visible");
                    visibleQueue.setAccessible(true);
                    queueSize = queue.getMethod("size");
                    queueNode = queue.getMethod("getNode", int.class);
                    queueDirection = queue.getMethod("getDirection", int.class);
                    nodeX = node.getMethod("getChunkX");
                    nodeY = node.getMethod("getChunkY");
                    nodeZ = node.getMethod("getChunkZ");
                    hasPaths = true;
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    DebugHudBackport.LOGGER.info("Sodium's section search queue cannot be read; the section path renderer is unavailable with it");
                    hasPaths = false;
                }
            }
        }

        static void forEach(Visitor visitor) {
            try {
                Object manager = renderManager.get(getInstance.invoke(null));
                if (manager == null) {
                    return;
                }
                if (hasPaths && culler.get(manager) != null && visibleQueue.getDeclaringClass().isInstance(culler.get(manager))) {
                    forEachInQueue(manager, visibleQueue.get(culler.get(manager)), visitor);
                } else {
                    forEachByScan(manager, visitor);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                DebugHudBackport.LOGGER.warn("Sodium's render section graph can no longer be read; the section renderers are unavailable", e);
                available = false;
            }
        }

        /**
         * The sections Sodium's last search reached, in the order it reached them. Its queue stores
         * the direction from each back to the section it came from, which is 1.16.1's source
         * direction turned around; a section is one step further than that section.
         */
        private static void forEachInQueue(Object manager, Object queue, Visitor visitor) throws ReflectiveOperationException {
            int size = (Integer) queueSize.invoke(queue);
            Long2IntOpenHashMap steps = new Long2IntOpenHashMap(size * 2);
            for (int i = 0; i < size; i++) {
                Object node = queueNode.invoke(queue, i);
                Direction towardsParent = (Direction) queueDirection.invoke(queue, i);
                int x = (Integer) nodeX.invoke(node);
                int y = (Integer) nodeY.invoke(node);
                int z = (Integer) nodeZ.invoke(node);
                int step = 0;
                if (towardsParent != null) {
                    step = steps.get(SectionPos.asLong(x + towardsParent.getStepX(), y + towardsParent.getStepY(), z + towardsParent.getStepZ())) + 1;
                }
                steps.put(SectionPos.asLong(x, y, z), step);
                visit(manager, x, y, z, towardsParent == null ? null : towardsParent.getOpposite(), step, visitor);
            }
        }

        /** Every section within the render distance that Sodium's last search reached, without paths. */
        private static void forEachByScan(Object manager, Visitor visitor) throws ReflectiveOperationException {
            Minecraft minecraft = Minecraft.getInstance();
            BlockPos camera = minecraft.gameRenderer.getMainCamera().getBlockPosition();
            int distance = minecraft.options.renderDistance;
            for (int x = (camera.getX() >> 4) - distance; x <= (camera.getX() >> 4) + distance; x++) {
                for (int z = (camera.getZ() >> 4) - distance; z <= (camera.getZ() >> 4) + distance; z++) {
                    for (int y = 0; y < SECTIONS_HIGH; y++) {
                        if ((Boolean) isChunkVisible.invoke(manager, x, y, z)) {
                            visit(manager, x, y, z, null, 0, visitor);
                        }
                    }
                }
            }
        }

        private static void visit(Object manager, int x, int y, int z, @Nullable Direction sourceDirection, int step, Visitor visitor)
                throws ReflectiveOperationException {
            Object container = getRender.invoke(manager, x, y, z);
            if (container == null) {
                return;
            }
            Object data = getData.invoke(container);
            VisibilitySet visibility = (VisibilitySet) getOcclusionData.invoke(data);
            visitor.visit(new BlockPos(x << 4, y << 4, z << 4), sourceDirection, step, !(Boolean) isEmpty.invoke(data),
                    visibility == null ? null : visibility::visibilityBetween);
        }
    }
}
