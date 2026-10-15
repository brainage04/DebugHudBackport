package io.github.brainage04.debughudbackport.debug.render;

import java.util.concurrent.atomic.AtomicInteger;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.chunk.LevelChunkSection;
import net.minecraft.world.phys.AABB;

/**
 * 26.4's {@code OctreeDebugRenderer} (chunk_section_octree), over this frame's render sections.
 * 26.4's octree only holds sections with blocks, so empty (all-air) sections are left out here too.
 */
final class OctreeDebugRenderer implements DebugRenderer {
    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        Octree octree = new Octree(SectionPos.of(minecraft.gameRenderer.getMainCamera().getBlockPosition()),
                minecraft.options.renderDistance, 16, 0);
        for (LevelRenderer.RenderChunkInfo info : minecraft.levelRenderer.renderChunks) {
            if (hasBlocks(info.chunk)) {
                octree.add(info.chunk);
            }
        }
        AtomicInteger count = new AtomicInteger();
        octree.visitNodes((node, fullyVisible, depth, isClose) -> renderNode(node, depth, fullyVisible, count, isClose), frustum, 32);
    }

    /** Whether the section's chunk is loaded and the section holds any block, as 26.4's octree requires. */
    static boolean hasBlocks(ChunkRenderDispatcher.RenderChunk section) {
        BlockPos origin = section.getOrigin();
        LevelChunk chunk = Minecraft.getInstance().level.getChunkSource()
                .getChunk(origin.getX() >> 4, origin.getZ() >> 4, false);
        int index = origin.getY() >> 4;
        if (chunk == null || index < 0 || index >= chunk.getSections().length) {
            return false;
        }
        return !LevelChunkSection.isEmpty(chunk.getSections()[index]);
    }

    private static void renderNode(Octree.Node node, int depth, boolean fullyVisible, AtomicInteger count, boolean isClose) {
        AABB aabb = node.getAABB();
        long size = Math.round((aabb.maxX - aabb.minX) / 16.0);
        if (size == 1L) {
            int number = count.incrementAndGet();
            int color = isClose ? 0xFF00FF00 : -1;
            Gizmos.billboardText(String.valueOf(number), aabb.getCenter(), TextStyle.forColorAndCentered(color).withScale(4.8F));
        }
        long colorNum = size + 5L;
        Gizmos.cuboid(
                aabb.deflate(0.1 * depth),
                GizmoStyle.stroke(Argb.colorFromFloat(
                        fullyVisible ? 0.4F : 1.0F, component(colorNum, 0.3F), component(colorNum, 0.8F), component(colorNum, 0.5F))));
    }

    private static float component(long size, float multiplier) {
        return Mth.frac(multiplier * (float) size) * 0.9F + 0.1F;
    }
}
