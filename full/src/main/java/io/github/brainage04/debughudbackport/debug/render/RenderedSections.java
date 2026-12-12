package io.github.brainage04.debughudbackport.debug.render;

import io.github.brainage04.debughudbackport.DebugHudBackport;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import org.jetbrains.annotations.Nullable;

final class RenderedSections {

    private static final int SECTION_SHIFT = 4;
    private static final boolean SODIUM = FabricLoader.getInstance().isModLoaded("sodium");

    private static final int SECTIONS_HIGH = 16;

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
        if (SODIUM && !SodiumGraph.available) {
            return "Sodium's section graph could not be read";
        }
        return null;
    }

    @Nullable
    static String pathsUnavailableReason() {
        final String reason = unavailableReason();
        if (reason != null) {
            return reason;
        }
        return SODIUM && !SodiumGraph.hasPaths
                ? "the paths of this Sodium version's section search cannot be read"
                : null;
    }

    static void forEach(final IVisitor visitor) {
        if (SODIUM) {
            if (SodiumGraph.available) {
                SodiumGraph.forEach(visitor);
            }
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

    private static final class SodiumGraph {
        static boolean available;
        static boolean hasPaths;
        private static Method getInstance;
        private static Field renderManager;
        private static Method isChunkVisible;
        private static Method getRender;
        private static Method getData;
        private static Method isEmpty;

        @Nullable private static Method getOcclusionData;

        @Nullable private static Method isVisibleThrough;

        @Nullable private static Method getDirection;

        @Nullable private static Field culler;

        private static Field visibleQueue;
        private static Method queueSize;
        private static Method queueNode;
        private static Method queueDirection;
        private static Method nodeX;
        private static Method nodeY;
        private static Method nodeZ;

        static {
            try {
                final Class<?> worldRenderer =
                        Class.forName(
                                "me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer");
                final Class<?> manager =
                        Class.forName(
                                "me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderManager");
                final Class<?> container =
                        Class.forName(
                                "me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderContainer");
                final Class<?> data =
                        Class.forName(
                                "me.jellysquid.mods.sodium.client.render.chunk.data.ChunkRenderData");
                getInstance = worldRenderer.getMethod("getInstance");
                renderManager = worldRenderer.getDeclaredField("chunkRenderManager");
                renderManager.setAccessible(true);
                isChunkVisible =
                        manager.getMethod("isChunkVisible", int.class, int.class, int.class);
                getRender = manager.getMethod("getRender", int.class, int.class, int.class);
                getData = container.getMethod("getData");
                isEmpty = data.getMethod("isEmpty");
                getOcclusionData = optionalMethod(data, "getOcclusionData");
                isVisibleThrough =
                        optionalMethod(
                                container, "isVisibleThrough", Direction.class, Direction.class);
                getDirection = optionalMethod(container, "getDirection");
                available = true;
            } catch (ReflectiveOperationException | RuntimeException | LinkageError e) {
                DebugHudBackport.LOGGER.warn(
                        "Sodium's render section graph cannot be read ({}); the section renderers are unavailable with it",
                        e.toString());
                available = false;
            }
            if (available) {
                try {
                    final Class<?> manager =
                            Class.forName(
                                    "me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderManager");
                    final Class<?> graphCuller =
                            Class.forName(
                                    "me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphCuller");
                    final Class<?> queue =
                            Class.forName(
                                    "me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphIterationQueue");
                    final Class<?> node =
                            Class.forName(
                                    "me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphNode");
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
                        DebugHudBackport.LOGGER.info(
                                "Sodium's section search cannot be read; the section path renderer is unavailable with it");
                    }
                }
                hasPaths = culler != null || getDirection != null;
            }
        }

        @Nullable
        private static Method optionalMethod(
                final Class<?> owner, final String name, final Class<?>... parameters) {
            try {
                return owner.getMethod(name, parameters);
            } catch (NoSuchMethodException e) {
                return null;
            }
        }

        static void forEach(final IVisitor visitor) {
            try {
                final Object manager = renderManager.get(getInstance.invoke(null));
                if (manager == null) {
                    return;
                }
                final Object cullerObject = culler == null ? null : culler.get(manager);
                if (cullerObject != null
                        && visibleQueue.getDeclaringClass().isInstance(cullerObject)) {
                    forEachInQueue(manager, visibleQueue.get(cullerObject), visitor);
                } else {
                    forEachByScan(manager, visitor);
                }
            } catch (ReflectiveOperationException | RuntimeException e) {
                DebugHudBackport.LOGGER.warn(
                        "Sodium's render section graph can no longer be read; the section renderers are unavailable",
                        e);
                available = false;
            }
        }

        private static void forEachInQueue(
                final Object manager, final Object queue, final IVisitor visitor)
                throws ReflectiveOperationException {
            final int size = (Integer) queueSize.invoke(queue);
            final Long2IntOpenHashMap steps = new Long2IntOpenHashMap(size * 2);
            for (int i = 0; i < size; i++) {
                final Object node = queueNode.invoke(queue, i);
                final Direction towardsParent = (Direction) queueDirection.invoke(queue, i);
                final int x = (Integer) nodeX.invoke(node);
                final int y = (Integer) nodeY.invoke(node);
                final int z = (Integer) nodeZ.invoke(node);
                int step = 0;
                if (towardsParent != null) {
                    step =
                            steps.get(
                                            SectionPos.asLong(
                                                    x + towardsParent.getStepX(),
                                                    y + towardsParent.getStepY(),
                                                    z + towardsParent.getStepZ()))
                                    + 1;
                }
                steps.put(SectionPos.asLong(x, y, z), step);
                final Object container = getRender.invoke(manager, x, y, z);
                if (container != null) {
                    visit(
                            container,
                            x,
                            y,
                            z,
                            towardsParent == null ? null : towardsParent.getOpposite(),
                            step,
                            visitor);
                }
            }
        }

        private static final class Reached {
            final int x;
            final int y;
            final int z;
            final Object container;
            @Nullable final Direction towardsParent;
            int step = UNKNOWN;

            Reached(
                    final int x,
                    final int y,
                    final int z,
                    final Object container,
                    @Nullable final Direction towardsParent) {
                this.x = x;
                this.y = y;
                this.z = z;
                this.container = container;
                this.towardsParent = towardsParent;
            }
        }

        private static final int UNKNOWN = -1;
        private static final int IN_PROGRESS = -2;

        private static void forEachByScan(final Object manager, final IVisitor visitor)
                throws ReflectiveOperationException {
            final Minecraft minecraft = Minecraft.getInstance();
            final BlockPos camera = minecraft.gameRenderer.getMainCamera().getBlockPosition();
            final int distance = minecraft.options.renderDistance;
            final List<Reached> reached = new ArrayList<>();
            final Long2ObjectOpenHashMap<Reached> byPosition = new Long2ObjectOpenHashMap<>();
            for (int x = (camera.getX() >> SECTION_SHIFT) - distance;
                    x <= (camera.getX() >> SECTION_SHIFT) + distance;
                    x++) {
                for (int z = (camera.getZ() >> SECTION_SHIFT) - distance;
                        z <= (camera.getZ() >> SECTION_SHIFT) + distance;
                        z++) {
                    for (int y = 0; y < SECTIONS_HIGH; y++) {
                        if (!(Boolean) isChunkVisible.invoke(manager, x, y, z)) {
                            continue;
                        }
                        final Object container = getRender.invoke(manager, x, y, z);
                        if (container == null) {
                            continue;
                        }
                        final Reached section =
                                new Reached(
                                        x,
                                        y,
                                        z,
                                        container,
                                        getDirection == null
                                                ? null
                                                : (Direction) getDirection.invoke(container));
                        reached.add(section);
                        byPosition.put(SectionPos.asLong(x, y, z), section);
                    }
                }
            }
            for (Reached section : reached) {
                final int step = getDirection == null ? 0 : stepOf(section, byPosition);
                visit(
                        section.container,
                        section.x,
                        section.y,
                        section.z,
                        section.towardsParent == null ? null : section.towardsParent.getOpposite(),
                        step,
                        visitor);
            }
        }

        private static int stepOf(
                final Reached section, final Long2ObjectOpenHashMap<Reached> byPosition) {
            if (section.step >= 0) {
                return section.step;
            }
            if (section.step == IN_PROGRESS) {
                return 0;
            }
            section.step = IN_PROGRESS;
            int step = 0;
            if (section.towardsParent != null) {
                final Direction towardsParent = section.towardsParent;
                final Reached parent =
                        byPosition.get(
                                SectionPos.asLong(
                                        section.x + towardsParent.getStepX(),
                                        section.y + towardsParent.getStepY(),
                                        section.z + towardsParent.getStepZ()));
                step = parent == null ? 1 : stepOf(parent, byPosition) + 1;
            }
            section.step = step;
            return step;
        }

        private static void visit(
                final Object container,
                final int x,
                final int y,
                final int z,
                final @Nullable Direction sourceDirection,
                final int step,
                final IVisitor visitor)
                throws ReflectiveOperationException {
            final Object data = getData.invoke(container);
            visitor.visit(
                    new BlockPos(x << SECTION_SHIFT, y << SECTION_SHIFT, z << SECTION_SHIFT),
                    sourceDirection,
                    step,
                    !(Boolean) isEmpty.invoke(data),
                    visibility(container, data));
        }

        @Nullable
        private static IFaceVisibility visibility(final Object container, final Object data)
                throws ReflectiveOperationException {
            if (getOcclusionData != null) {
                final VisibilitySet visibility = (VisibilitySet) getOcclusionData.invoke(data);
                return visibility == null ? null : visibility::visibilityBetween;
            }
            if (isVisibleThrough != null) {
                return (from, to) -> {
                    try {
                        return (Boolean) isVisibleThrough.invoke(container, from, to);
                    } catch (ReflectiveOperationException | RuntimeException e) {
                        DebugHudBackport.LOGGER.warn(
                                "Sodium's section visibility can no longer be read; the section renderers are unavailable",
                                e);
                        available = false;
                        return false;
                    }
                };
            }
            return null;
        }
    }
}
