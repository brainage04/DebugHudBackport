package io.github.brainage04.debughudbackport.debug.render;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

/**
 * 26.4's octree only holds sections with blocks, so empty (all-air) sections are left out here too.
 */
final class OctreeDebugRenderer implements IDebugRenderer {

    private static final float LABEL_SCALE = 4.8F;
    private static final float FULLY_VISIBLE_ALPHA = 0.4F;
    private static final float RED_MULTIPLIER = 0.3F;
    private static final float GREEN_MULTIPLIER = 0.8F;
    private static final float BLUE_MULTIPLIER = 0.5F;
    private static final float COLOR_RANGE = 0.9F;
    private static final float COLOR_MINIMUM = 0.1F;
    private static final double DEPTH_DEFLATE_STEP = 0.1;
    private static final int CLOSE_DISTANCE = 32;

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Octree octree =
                new Octree(
                        SectionPos.of(minecraft.gameRenderer.getMainCamera().getBlockPosition()),
                        minecraft.options.renderDistance,
                        16,
                        0);
        RenderedSections.forEach(
                (origin, sourceDirection, step, hasRenderableLayers, visibility) -> {
                    if (hasBlocks(origin)) {
                        octree.add(origin);
                    }
                });
        final AtomicInteger count = new AtomicInteger();
        octree.visitNodes(
                (node, fullyVisible, depth, isClose) ->
                        renderNode(node, depth, fullyVisible, count, isClose),
                frustum,
                CLOSE_DISTANCE);
    }

    static boolean hasBlocks(final BlockPos origin) {
        final LevelChunk chunk =
                Minecraft.getInstance()
                        .level
                        .getChunkSource()
                        .getChunk(origin.getX() >> 4, origin.getZ() >> 4, false);
        final int index = origin.getY() >> 4;
        if (chunk == null || index < 0 || index >= chunk.getSections().length) {
            return false;
        }
        return !LevelChunkSection.isEmpty(chunk.getSections()[index]);
    }

    private static void renderNode(
            final Octree.INode node,
            final int depth,
            final boolean fullyVisible,
            final AtomicInteger count,
            final boolean isClose) {
        final AABB aabb = node.getAABB();
        final long size = Math.round((aabb.maxX - aabb.minX) / 16.0);
        if (size == 1L) {
            final int number = count.incrementAndGet();
            final int color = isClose ? 0xFF00FF00 : -1;
            Gizmos.billboardText(
                    String.valueOf(number),
                    aabb.getCenter(),
                    TextStyle.forColorAndCentered(color).withScale(LABEL_SCALE));
        }
        final long colorNum = size + 5L;
        Gizmos.cuboid(
                aabb.deflate(DEPTH_DEFLATE_STEP * depth),
                GizmoStyle.stroke(
                        Argb.colorFromFloat(
                                fullyVisible ? FULLY_VISIBLE_ALPHA : 1.0F,
                                component(colorNum, RED_MULTIPLIER),
                                component(colorNum, GREEN_MULTIPLIER),
                                component(colorNum, BLUE_MULTIPLIER))));
    }

    private static float component(final long size, final float multiplier) {
        return Mth.frac(multiplier * (float) size) * COLOR_RANGE + COLOR_MINIMUM;
    }
}
