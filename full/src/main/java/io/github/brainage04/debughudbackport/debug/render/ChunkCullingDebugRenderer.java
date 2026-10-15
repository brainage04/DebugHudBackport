package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.chunk.ChunkRenderDispatcher;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 26.4's {@code ChunkCullingDebugRenderer} (chunk_section_paths, chunk_section_visibility), drawn
 * from 1.16.1's own section graph: each section records one source direction, where 26.4 records
 * several, and 1.16.1's compiled sections answer the same face-to-face visibility question.
 */
final class ChunkCullingDebugRenderer implements DebugRenderer {
    private static final Direction[] DIRECTIONS = Direction.values();

    private final boolean sectionPath;
    private final boolean sectionVisibility;

    ChunkCullingDebugRenderer(boolean sectionPath, boolean sectionVisibility) {
        this.sectionPath = sectionPath;
        this.sectionVisibility = sectionVisibility;
    }

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        for (LevelRenderer.RenderChunkInfo info : Minecraft.getInstance().levelRenderer.renderChunks) {
            ChunkRenderDispatcher.RenderChunk section = info.chunk;
            // 26.4 iterates its octree's visible sections, which never include empty ones.
            if (!OctreeDebugRenderer.hasBlocks(section)) {
                continue;
            }
            BlockPos origin = section.getOrigin();
            if (sectionPath) {
                int color = info.step == 0 ? 0 : Mth.hsvToRgb(info.step / 50.0F, 0.9F, 0.9F);
                Direction direction = info.sourceDirection;
                if (direction != null) {
                    Gizmos.line(
                            new Vec3(origin.getX() + 8.0, origin.getY() + 8.0, origin.getZ() + 8.0),
                            new Vec3(origin.getX() + 8 - 16 * direction.getStepX(), origin.getY() + 8 - 16 * direction.getStepY(),
                                    origin.getZ() + 8 - 16 * direction.getStepZ()),
                            Argb.opaque(color));
                }
            }
            if (sectionVisibility && !section.getCompiledChunk().hasNoRenderableLayers()) {
                int hidden = 0;
                for (Direction direction1 : DIRECTIONS) {
                    for (Direction direction2 : DIRECTIONS) {
                        if (!section.getCompiledChunk().facesCanSeeEachother(direction1, direction2)) {
                            hidden++;
                            Gizmos.line(
                                    new Vec3(origin.getX() + 8 + 8 * direction1.getStepX(), origin.getY() + 8 + 8 * direction1.getStepY(),
                                            origin.getZ() + 8 + 8 * direction1.getStepZ()),
                                    new Vec3(origin.getX() + 8 + 8 * direction2.getStepX(), origin.getY() + 8 + 8 * direction2.getStepY(),
                                            origin.getZ() + 8 + 8 * direction2.getStepZ()),
                                    Argb.color(255, 255, 0, 0));
                        }
                    }
                }
                if (hidden > 0) {
                    AABB box = new AABB(origin.getX(), origin.getY(), origin.getZ(), origin.getX() + 16, origin.getY() + 16, origin.getZ() + 16);
                    Gizmos.cuboid(box.deflate(0.5), GizmoStyle.fill(Argb.colorFromFloat(0.2F, 0.9F, 0.9F, 0.0F)));
                }
            }
        }
    }
}
