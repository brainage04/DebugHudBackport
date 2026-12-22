package io.github.brainage04.debughudbackport.debug.render;

import io.github.brainage04.debughudbackport.mixin.sodium.IChunkGraphCullerAccessor;
import io.github.brainage04.debughudbackport.mixin.sodium.IChunkRenderManagerAccessor;
import io.github.brainage04.debughudbackport.mixin.sodium.ISodiumMacContainerInvoker;
import io.github.brainage04.debughudbackport.mixin.sodium.ISodiumWorldRendererAccessor;
import it.unimi.dsi.fastutil.longs.Long2IntOpenHashMap;
import it.unimi.dsi.fastutil.longs.Long2ObjectOpenHashMap;
import java.util.ArrayList;
import java.util.List;
import me.jellysquid.mods.sodium.client.render.SodiumWorldRenderer;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderContainer;
import me.jellysquid.mods.sodium.client.render.chunk.ChunkRenderManager;
import me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphIterationQueue;
import me.jellysquid.mods.sodium.client.render.chunk.cull.graph.ChunkGraphNode;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.chunk.VisibilitySet;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import org.jetbrains.annotations.Nullable;

/** Sodium's render section graph. Load this class only when Sodium is installed. */
final class SodiumSections {
    private static final int SECTION_SHIFT = 4;
    private static final int SECTIONS_HIGH = 16;
    private static final boolean SODIUM_MAC =
            FabricLoader.getInstance().isModLoaded(SodiumMixinPlugin.SODIUM_MAC_ID);

    private static final int UNKNOWN = -1;
    private static final int IN_PROGRESS = -2;

    private SodiumSections() {}

    static void forEach(final RenderedSections.IVisitor visitor) {
        final ChunkRenderManager<?> manager =
                ((ISodiumWorldRendererAccessor) SodiumWorldRenderer.getInstance())
                        .debughudbackport$chunkRenderManager();
        if (manager == null) {
            return;
        }
        if (SODIUM_MAC) {
            forEachByScan(manager, visitor);
        } else {
            forEachInQueue(manager, visitor);
        }
    }

    private static void forEachInQueue(
            final ChunkRenderManager<?> manager, final RenderedSections.IVisitor visitor) {
        final ChunkGraphIterationQueue queue =
                ((IChunkGraphCullerAccessor)
                                ((IChunkRenderManagerAccessor) manager).debughudbackport$culler())
                        .debughudbackport$visible();
        final int size = queue.size();
        final Long2IntOpenHashMap steps = new Long2IntOpenHashMap(size * 2);
        for (int i = 0; i < size; i++) {
            final ChunkGraphNode node = queue.getNode(i);
            final Direction towardsParent = queue.getDirection(i);
            final int x = node.getChunkX();
            final int y = node.getChunkY();
            final int z = node.getChunkZ();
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
            final ChunkRenderContainer<?> container = manager.getRender(x, y, z);
            if (container != null) {
                final VisibilitySet visibility = container.getData().getOcclusionData();
                visit(
                        container,
                        x,
                        y,
                        z,
                        towardsParent,
                        step,
                        visibility == null ? null : visibility::visibilityBetween,
                        visitor);
            }
        }
    }

    private static final class Reached {
        final int x;
        final int y;
        final int z;
        final ChunkRenderContainer<?> container;
        @Nullable final Direction towardsParent;
        int step = UNKNOWN;

        Reached(
                final int x,
                final int y,
                final int z,
                final ChunkRenderContainer<?> container,
                @Nullable final Direction towardsParent) {
            this.x = x;
            this.y = y;
            this.z = z;
            this.container = container;
            this.towardsParent = towardsParent;
        }
    }

    /** Sodium Mac has no queue; each of its sections remembers how it was reached. */
    private static void forEachByScan(
            final ChunkRenderManager<?> manager, final RenderedSections.IVisitor visitor) {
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
                    if (!manager.isChunkVisible(x, y, z)) {
                        continue;
                    }
                    final ChunkRenderContainer<?> container = manager.getRender(x, y, z);
                    if (container == null) {
                        continue;
                    }
                    final Reached section =
                            new Reached(
                                    x,
                                    y,
                                    z,
                                    container,
                                    ((ISodiumMacContainerInvoker) container)
                                            .debughudbackport$getDirection());
                    reached.add(section);
                    byPosition.put(SectionPos.asLong(x, y, z), section);
                }
            }
        }
        for (Reached section : reached) {
            visit(
                    section.container,
                    section.x,
                    section.y,
                    section.z,
                    section.towardsParent,
                    stepOf(section, byPosition),
                    ((ISodiumMacContainerInvoker) section.container)
                            ::debughudbackport$isVisibleThrough,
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
            final ChunkRenderContainer<?> container,
            final int x,
            final int y,
            final int z,
            @Nullable final Direction towardsParent,
            final int step,
            final RenderedSections.@Nullable IFaceVisibility visibility,
            final RenderedSections.IVisitor visitor) {
        visitor.visit(
                new BlockPos(x << SECTION_SHIFT, y << SECTION_SHIFT, z << SECTION_SHIFT),
                towardsParent == null ? null : towardsParent.getOpposite(),
                step,
                !container.getData().isEmpty(),
                visibility);
    }
}
