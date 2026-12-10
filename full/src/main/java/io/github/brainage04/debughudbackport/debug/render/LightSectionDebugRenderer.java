package io.github.brainage04.debughudbackport.debug.render;

import java.time.Duration;
import java.time.Instant;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;
import org.jetbrains.annotations.Nullable;

/**
 * 26.4's {@code LightSectionDebugRenderer}: the light engine's sections within 10 sections, yellow
 * where the section has light and block data, dark green where it only has light. 1.16.1 reports
 * the same three states as 26.4's {@code SectionType} through {@code getDebugData}: 0 light and
 * data, 1 light only, 2 empty.
 */
final class LightSectionDebugRenderer implements IDebugRenderer {

    private static final int SECTION_SIZE = 16;
    private static final Duration REFRESH_INTERVAL = Duration.ofMillis(500L);
    private static final int RADIUS = 10;
    private static final int LIGHT_AND_BLOCKS_COLOR = Argb.colorFromFloat(0.25F, 1.0F, 1.0F, 0.0F);
    private static final int LIGHT_ONLY_COLOR = Argb.colorFromFloat(0.125F, 0.25F, 0.125F, 0.0F);

    private final LightLayer lightLayer;
    private Instant lastUpdateTime = Instant.now();
    @Nullable private SectionData data;

    LightSectionDebugRenderer(final LightLayer lightLayer) {
        this.lightLayer = lightLayer;
    }

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        if (!RendererAvailability.lightSectionStates()) {
            return;
        }
        final Instant time = Instant.now();
        final Minecraft minecraft = Minecraft.getInstance();
        if (this.data == null
                || Duration.between(this.lastUpdateTime, time).compareTo(REFRESH_INTERVAL) > 0) {
            this.lastUpdateTime = time;
            this.data =
                    new SectionData(
                            minecraft.level.getLightEngine(),
                            SectionPos.of(minecraft.player.blockPosition()),
                            RADIUS,
                            this.lightLayer);
        }
        renderEdges(this.data.lightAndBlocksShape, this.data.minPos, LIGHT_AND_BLOCKS_COLOR);
        renderEdges(this.data.lightShape, this.data.minPos, LIGHT_ONLY_COLOR);
        renderFaces(this.data.lightAndBlocksShape, this.data.minPos, LIGHT_AND_BLOCKS_COLOR);
        renderFaces(this.data.lightShape, this.data.minPos, LIGHT_ONLY_COLOR);
    }

    private static void renderFaces(
            final DiscreteVoxelShape shape, final SectionPos minSection, final int color) {
        shape.forAllFaces(
                (direction, x, y, z) -> {
                    final Vec3 cornerA =
                            new Vec3(
                                    (x + minSection.getX()) * 16,
                                    (y + minSection.getY()) * 16,
                                    (z + minSection.getZ()) * 16);
                    final Vec3 cornerB = cornerA.add(16.0, 16.0, 16.0);
                    Gizmos.rect(cornerA, cornerB, direction, GizmoStyle.fill(color));
                });
    }

    private static void renderEdges(
            final DiscreteVoxelShape shape, final SectionPos minSection, final int color) {
        shape.forAllEdges(
                (x0, y0, z0, x1, y1, z1) ->
                        Gizmos.line(
                                new Vec3(
                                        (x0 + minSection.getX()) * SECTION_SIZE,
                                        (y0 + minSection.getY()) * SECTION_SIZE,
                                        (z0 + minSection.getZ()) * SECTION_SIZE),
                                new Vec3(
                                        (x1 + minSection.getX()) * SECTION_SIZE,
                                        (y1 + minSection.getY()) * SECTION_SIZE,
                                        (z1 + minSection.getZ()) * SECTION_SIZE),
                                Argb.opaque(color)),
                true);
    }

    private static final class SectionData {
        private final DiscreteVoxelShape lightAndBlocksShape;
        private final DiscreteVoxelShape lightShape;
        private final SectionPos minPos;

        private SectionData(
                final LevelLightEngine engine,
                final SectionPos centerPos,
                final int radius,
                final LightLayer lightLayer) {
            final int size = radius * 2 + 1;
            this.lightAndBlocksShape = new BitSetDiscreteVoxelShape(size, size, size);
            this.lightShape = new BitSetDiscreteVoxelShape(size, size, size);
            for (int z = 0; z < size; z++) {
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) {
                        final SectionPos pos =
                                SectionPos.of(
                                        centerPos.x() + x - radius,
                                        centerPos.y() + y - radius,
                                        centerPos.z() + z - radius);
                        final String type = engine.getDebugData(lightLayer, pos);
                        if ("0".equals(type)) {
                            this.lightAndBlocksShape.setFull(x, y, z, true, true);
                            this.lightShape.setFull(x, y, z, true, true);
                        } else if ("1".equals(type)) {
                            this.lightShape.setFull(x, y, z, true, true);
                        }
                    }
                }
            }
            this.minPos =
                    SectionPos.of(
                            centerPos.x() - radius, centerPos.y() - radius, centerPos.z() - radius);
        }
    }
}
