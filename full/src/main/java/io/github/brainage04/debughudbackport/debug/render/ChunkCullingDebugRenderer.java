package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * 26.4's {@code ChunkCullingDebugRenderer} (chunk_section_paths, chunk_section_visibility), drawn
 * from the level renderer's section graph ({@link RenderedSections}): in 1.16.1's each section
 * records one source direction, where 26.4 records several, and its compiled sections answer the
 * same face-to-face visibility question. Sodium's graph answers the visibility question but records
 * no paths.
 */
final class ChunkCullingDebugRenderer implements IDebugRenderer {

    private static final float FILL_ALPHA = 0.2F;
    private static final float FILL_COLOR_CHANNEL = 0.9F;
    private static final double SECTION_HALF_DOUBLE = 8.0;
    private static final int MAX_CHANNEL = 255;
    private static final double BOX_DEFLATE = 0.5;
    private static final int SECTION_SIZE = 16;
    private static final int SECTION_HALF = 8;
    private static final Direction[] DIRECTIONS = Direction.values();

    private final boolean sectionPath;
    private final boolean sectionVisibility;

    ChunkCullingDebugRenderer(final boolean sectionPath, final boolean sectionVisibility) {
        this.sectionPath = sectionPath;
        this.sectionVisibility = sectionVisibility;
    }

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        RenderedSections.forEach(
                (origin, sourceDirection, step, hasRenderableLayers, visibility) -> {
                    // 26.4 iterates its octree's visible sections, which never include empty ones.
                    if (!OctreeDebugRenderer.hasBlocks(origin)) {
                        return;
                    }
                    if (this.sectionPath) {
                        final int color = step == 0 ? 0 : Mth.hsvToRgb(step / 50.0F, 0.9F, 0.9F);
                        if (sourceDirection != null) {
                            Gizmos.line(
                                    new Vec3(
                                            origin.getX() + SECTION_HALF_DOUBLE,
                                            origin.getY() + SECTION_HALF_DOUBLE,
                                            origin.getZ() + SECTION_HALF_DOUBLE),
                                    new Vec3(
                                            origin.getX()
                                                    + SECTION_HALF
                                                    - SECTION_SIZE * sourceDirection.getStepX(),
                                            origin.getY()
                                                    + SECTION_HALF
                                                    - SECTION_SIZE * sourceDirection.getStepY(),
                                            origin.getZ()
                                                    + SECTION_HALF
                                                    - SECTION_SIZE * sourceDirection.getStepZ()),
                                    Argb.opaque(color));
                        }
                    }
                    if (this.sectionVisibility && hasRenderableLayers && visibility != null) {
                        int hidden = 0;
                        for (Direction direction1 : DIRECTIONS) {
                            for (Direction direction2 : DIRECTIONS) {
                                if (!visibility.canSee(direction1, direction2)) {
                                    hidden++;
                                    Gizmos.line(
                                            new Vec3(
                                                    origin.getX()
                                                            + SECTION_HALF
                                                            + SECTION_HALF * direction1.getStepX(),
                                                    origin.getY()
                                                            + SECTION_HALF
                                                            + SECTION_HALF * direction1.getStepY(),
                                                    origin.getZ()
                                                            + SECTION_HALF
                                                            + SECTION_HALF * direction1.getStepZ()),
                                            new Vec3(
                                                    origin.getX()
                                                            + SECTION_HALF
                                                            + SECTION_HALF * direction2.getStepX(),
                                                    origin.getY()
                                                            + SECTION_HALF
                                                            + SECTION_HALF * direction2.getStepY(),
                                                    origin.getZ()
                                                            + SECTION_HALF
                                                            + SECTION_HALF * direction2.getStepZ()),
                                            Argb.color(MAX_CHANNEL, MAX_CHANNEL, 0, 0));
                                }
                            }
                        }
                        if (hidden > 0) {
                            final AABB box =
                                    new AABB(
                                            origin.getX(),
                                            origin.getY(),
                                            origin.getZ(),
                                            origin.getX() + 16,
                                            origin.getY() + 16,
                                            origin.getZ() + 16);
                            Gizmos.cuboid(
                                    box.deflate(BOX_DEFLATE),
                                    GizmoStyle.fill(
                                            Argb.colorFromFloat(
                                                    FILL_ALPHA,
                                                    FILL_COLOR_CHANNEL,
                                                    FILL_COLOR_CHANNEL,
                                                    0.0F)));
                        }
                    }
                });
    }
}
