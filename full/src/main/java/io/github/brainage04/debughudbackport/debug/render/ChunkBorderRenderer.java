package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class ChunkBorderRenderer implements IDebugRenderer {

    private static final double CHUNK_SIZE_DOUBLE = 16.0;
    private static final float NEIGHBOR_LINE_ALPHA = 0.5F;
    private static final float LINE_WIDTH = 4.0F;
    private static final int CHUNK_SIZE = 16;
    private static final int NEIGHBOR_RANGE_END = 32;
    private static final int CELL_BORDER = Argb.color(255, 0, 155, 155);
    private static final int YELLOW = Argb.color(255, 255, 255, 0);
    private static final int MAJOR_LINES = Argb.colorFromFloat(1.0F, 0.25F, 0.25F, 1.0F);

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Entity cameraEntity = minecraft.getCameraEntity();
        final int minY = 0;
        final int maxY = minecraft.level.getMaxBuildHeight() - 1;
        final float ymin = minY;
        final float ymax = maxY + 1;
        final SectionPos cameraPos = SectionPos.of(cameraEntity.blockPosition());
        final double xstart = cameraPos.minBlockX();
        final double zstart = cameraPos.minBlockZ();
        for (int x = -CHUNK_SIZE; x <= NEIGHBOR_RANGE_END; x += CHUNK_SIZE) {
            for (int z = -CHUNK_SIZE; z <= NEIGHBOR_RANGE_END; z += CHUNK_SIZE) {
                Gizmos.line(
                        new Vec3(xstart + x, ymin, zstart + z),
                        new Vec3(xstart + x, ymax, zstart + z),
                        Argb.colorFromFloat(NEIGHBOR_LINE_ALPHA, 1.0F, 0.0F, 0.0F),
                        LINE_WIDTH);
            }
        }
        for (int x = 2; x < CHUNK_SIZE; x += 2) {
            final int color = x % 4 == 0 ? CELL_BORDER : YELLOW;
            Gizmos.line(
                    new Vec3(xstart + x, ymin, zstart),
                    new Vec3(xstart + x, ymax, zstart),
                    color,
                    1.0F);
            Gizmos.line(
                    new Vec3(xstart + x, ymin, zstart + CHUNK_SIZE_DOUBLE),
                    new Vec3(xstart + x, ymax, zstart + CHUNK_SIZE_DOUBLE),
                    color,
                    1.0F);
        }
        for (int z = 2; z < CHUNK_SIZE; z += 2) {
            final int color = z % 4 == 0 ? CELL_BORDER : YELLOW;
            Gizmos.line(
                    new Vec3(xstart, ymin, zstart + z),
                    new Vec3(xstart, ymax, zstart + z),
                    color,
                    1.0F);
            Gizmos.line(
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, ymin, zstart + z),
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, ymax, zstart + z),
                    color,
                    1.0F);
        }
        for (int y = minY; y <= maxY + 1; y += 2) {
            final float yline = y;
            final int color = y % 8 == 0 ? CELL_BORDER : YELLOW;
            Gizmos.line(
                    new Vec3(xstart, yline, zstart),
                    new Vec3(xstart, yline, zstart + CHUNK_SIZE_DOUBLE),
                    color,
                    1.0F);
            Gizmos.line(
                    new Vec3(xstart, yline, zstart + CHUNK_SIZE_DOUBLE),
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, yline, zstart + CHUNK_SIZE_DOUBLE),
                    color,
                    1.0F);
            Gizmos.line(
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, yline, zstart + CHUNK_SIZE_DOUBLE),
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, yline, zstart),
                    color,
                    1.0F);
            Gizmos.line(
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, yline, zstart),
                    new Vec3(xstart, yline, zstart),
                    color,
                    1.0F);
        }
        for (int x = 0; x <= CHUNK_SIZE; x += CHUNK_SIZE) {
            for (int z = 0; z <= CHUNK_SIZE; z += CHUNK_SIZE) {
                Gizmos.line(
                        new Vec3(xstart + x, ymin, zstart + z),
                        new Vec3(xstart + x, ymax, zstart + z),
                        MAJOR_LINES,
                        LINE_WIDTH);
            }
        }
        Gizmos.cuboid(
                        new AABB(
                                cameraPos.minBlockX(),
                                cameraPos.minBlockY(),
                                cameraPos.minBlockZ(),
                                cameraPos.maxBlockX() + 1,
                                cameraPos.maxBlockY() + 1,
                                cameraPos.maxBlockZ() + 1),
                        GizmoStyle.stroke(MAJOR_LINES, 1.0F))
                .setAlwaysOnTop();
        for (int y = minY; y <= maxY + 1; y += CHUNK_SIZE) {
            Gizmos.line(
                    new Vec3(xstart, y, zstart),
                    new Vec3(xstart, y, zstart + CHUNK_SIZE_DOUBLE),
                    MAJOR_LINES,
                    LINE_WIDTH);
            Gizmos.line(
                    new Vec3(xstart, y, zstart + CHUNK_SIZE_DOUBLE),
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, y, zstart + CHUNK_SIZE_DOUBLE),
                    MAJOR_LINES,
                    LINE_WIDTH);
            Gizmos.line(
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, y, zstart + CHUNK_SIZE_DOUBLE),
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, y, zstart),
                    MAJOR_LINES,
                    LINE_WIDTH);
            Gizmos.line(
                    new Vec3(xstart + CHUNK_SIZE_DOUBLE, y, zstart),
                    new Vec3(xstart, y, zstart),
                    MAJOR_LINES,
                    LINE_WIDTH);
        }
    }
}
