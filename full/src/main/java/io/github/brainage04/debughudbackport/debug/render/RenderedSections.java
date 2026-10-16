package io.github.brainage04.debughudbackport.debug.render;

import io.github.brainage04.debughudbackport.DebugHudBackport;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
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
 * each was reached from and the step; Sodium replaces that graph with its own, which is read by
 * reflection (the mod has no dependency on Sodium). Two layouts are known:
 *   - Sodium 2.x (MCSR's 2.4.1 and 2.5.1): the breadth first search keeps its visited sections in
 *     order with the direction each was reached from, and the path's steps follow from the order.
 *   - Sodium Mac 3.5.1, an older Sodium: every section remembers the direction it was reached from
 *     and its own face to face visibility, and the steps follow from walking back along those
 *     directions.
 * If only a section's visibility query can be used (another version), the sections come without
 * paths.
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

    /** Sodium's {@code SodiumWorldRenderer} to {@code ChunkRenderManager}, by reflection. */
    private static final class SodiumGraph {
        /** False when the classes are not as expected, or once a call into them has failed. */
        static boolean available;
        /** Whether the sections' paths can be read, from the search's queue or the sections themselves. */
        static boolean hasPaths;
        private static Method getInstance;
        private static Field renderManager;
        private static Method isChunkVisible;
        private static Method getRender;
        private static Method getData;
        private static Method isEmpty;
        /** Sodium 2.x: the section data's visibility, null in Sodium Mac. */
        @Nullable
        private static Method getOcclusionData;
        /** Sodium Mac: the section's own visibility query, null in Sodium 2.x. */
        @Nullable
        private static Method isVisibleThrough;
        /** Sodium Mac: the direction back to the section a section was reached from, null in Sodium 2.x. */
        @Nullable
        private static Method getDirection;
        /** Sodium 2.x: the breadth first search's queue, null when it cannot be read. */
        @Nullable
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
                getOcclusionData = optionalMethod(data, "getOcclusionData");
                isVisibleThrough = optionalMethod(container, "isVisibleThrough", Direction.class, Direction.class);
                getDirection = optionalMethod(container, "getDirection");
                available = true;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                DebugHudBackport.LOGGER.warn("Sodium's render section graph cannot be read ({}); the section renderers are unavailable with it", e.toString());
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
                } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                    culler = null;
                    if (getDirection == null) {
                        DebugHudBackport.LOGGER.info("Sodium's section search cannot be read; the section path renderer is unavailable with it");
                    }
                }
                hasPaths = culler != null || getDirection != null;
            }
        }

        @Nullable
        private static Method optionalMethod(Class<?> owner, String name, Class<?>... parameters) {
            try {
                return owner.getMethod(name, parameters);
            } catch (NoSuchMethodException e) {
                return null;
            }
        }

        static void forEach(Visitor visitor) {
            try {
                Object manager = renderManager.get(getInstance.invoke(null));
                if (manager == null) {
                    return;
                }
                Object cullerObject = culler == null ? null : culler.get(manager);
                if (cullerObject != null && visibleQueue.getDeclaringClass().isInstance(cullerObject)) {
                    forEachInQueue(manager, visibleQueue.get(cullerObject), visitor);
                } else {
                    forEachByScan(manager, visitor);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                DebugHudBackport.LOGGER.warn("Sodium's render section graph can no longer be read; the section renderers are unavailable", e);
                available = false;
            }
        }

        /**
         * The sections Sodium 2.x's last search reached, in the order it reached them. Its queue
         * stores the direction from each back to the section it came from, which is 1.16.1's source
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
                Object container = getRender.invoke(manager, x, y, z);
                if (container != null) {
                    visit(container, x, y, z, towardsParent == null ? null : towardsParent.getOpposite(), step, visitor);
                }
            }
        }

        /** A section Sodium's last search reached, with the direction back to the section before it. */
        private static final class Reached {
            final int x;
            final int y;
            final int z;
            final Object container;
            @Nullable
            final Direction towardsParent;
            /** The step along the path, or one of the two markers. */
            int step = UNKNOWN;

            Reached(int x, int y, int z, Object container, @Nullable Direction towardsParent) {
                this.x = x;
                this.y = y;
                this.z = z;
                this.container = container;
                this.towardsParent = towardsParent;
            }
        }

        private static final int UNKNOWN = -1;
        private static final int IN_PROGRESS = -2;

        /**
         * Every section within the render distance that Sodium's last search reached. Sodium Mac
         * keeps the direction each came from on the section, so the steps are found by walking
         * back along them; a version that does not has no paths.
         */
        private static void forEachByScan(Object manager, Visitor visitor) throws ReflectiveOperationException {
            Minecraft minecraft = Minecraft.getInstance();
            BlockPos camera = minecraft.gameRenderer.getMainCamera().getBlockPosition();
            int distance = minecraft.options.renderDistance;
            List<Reached> reached = new ArrayList<>();
            Long2ObjectOpenHashMap<Reached> byPosition = new Long2ObjectOpenHashMap<>();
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
                        Reached section = new Reached(x, y, z, container, getDirection == null ? null : (Direction) getDirection.invoke(container));
                        reached.add(section);
                        byPosition.put(SectionPos.asLong(x, y, z), section);
                    }
                }
            }
            for (Reached section : reached) {
                int step = getDirection == null ? 0 : stepOf(section, byPosition);
                visit(section.container, section.x, section.y, section.z, section.towardsParent == null ? null : section.towardsParent.getOpposite(), step, visitor);
            }
        }

        private static int stepOf(Reached section, Long2ObjectOpenHashMap<Reached> byPosition) {
            if (section.step >= 0) {
                return section.step;
            }
            if (section.step == IN_PROGRESS) {
                // a loop in the directions, which a search's tree does not have
                return 0;
            }
            section.step = IN_PROGRESS;
            int step = 0;
            if (section.towardsParent != null) {
                Direction towardsParent = section.towardsParent;
                Reached parent = byPosition.get(SectionPos.asLong(
                        section.x + towardsParent.getStepX(), section.y + towardsParent.getStepY(), section.z + towardsParent.getStepZ()));
                step = parent == null ? 1 : stepOf(parent, byPosition) + 1;
            }
            section.step = step;
            return step;
        }

        private static void visit(Object container, int x, int y, int z, @Nullable Direction sourceDirection, int step, Visitor visitor)
                throws ReflectiveOperationException {
            Object data = getData.invoke(container);
            visitor.visit(new BlockPos(x << 4, y << 4, z << 4), sourceDirection, step, !(Boolean) isEmpty.invoke(data), visibility(container, data));
        }

        @Nullable
        private static FaceVisibility visibility(Object container, Object data) throws ReflectiveOperationException {
            if (getOcclusionData != null) {
                VisibilitySet visibility = (VisibilitySet) getOcclusionData.invoke(data);
                return visibility == null ? null : visibility::visibilityBetween;
            }
            if (isVisibleThrough != null) {
                return (from, to) -> {
                    try {
                        return (Boolean) isVisibleThrough.invoke(container, from, to);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        DebugHudBackport.LOGGER.warn("Sodium's section visibility can no longer be read; the section renderers are unavailable", e);
                        available = false;
                        return false;
                    }
                };
            }
            return null;
        }
    }
}
