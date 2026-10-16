package io.github.brainage04.debughudbackport.debug.render;

import java.time.Duration;
import java.time.Instant;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Direction;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.lighting.LevelLightEngine;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.BitSetDiscreteVoxelShape;
import net.minecraft.world.phys.shapes.DiscreteVoxelShape;

/**
 * 26.4's {@code LightSectionDebugRenderer}: the light engine's sections within 10 sections, yellow
 * where the section has light and block data, dark green where it only has light. 1.16.1 reports
 * the same three states as 26.4's {@code SectionType} through {@code getDebugData}: 0 light and
 * data, 1 light only, 2 empty.
 */
final class LightSectionDebugRenderer implements DebugRenderer {
    private static final Duration REFRESH_INTERVAL = Duration.ofMillis(500L);
    private static final int RADIUS = 10;
    private static final int LIGHT_AND_BLOCKS_COLOR = Argb.colorFromFloat(0.25F, 1.0F, 1.0F, 0.0F);
    private static final int LIGHT_ONLY_COLOR = Argb.colorFromFloat(0.125F, 0.25F, 0.125F, 0.0F);

    private final LightLayer lightLayer;
    private Instant lastUpdateTime = Instant.now();
    @Nullable
    private SectionData data;

    LightSectionDebugRenderer(LightLayer lightLayer) {
        this.lightLayer = lightLayer;
    }

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        if (!RendererAvailability.lightSectionStates()) {
            return;
        }
        Instant time = Instant.now();
        Minecraft minecraft = Minecraft.getInstance();
        if (data == null || Duration.between(lastUpdateTime, time).compareTo(REFRESH_INTERVAL) > 0) {
            lastUpdateTime = time;
            data = new SectionData(minecraft.level.getLightEngine(), SectionPos.of(minecraft.player.blockPosition()), RADIUS, lightLayer);
        }
        renderEdges(data.lightAndBlocksShape, data.minPos, LIGHT_AND_BLOCKS_COLOR);
        renderEdges(data.lightShape, data.minPos, LIGHT_ONLY_COLOR);
        renderFaces(data.lightAndBlocksShape, data.minPos, LIGHT_AND_BLOCKS_COLOR);
        renderFaces(data.lightShape, data.minPos, LIGHT_ONLY_COLOR);
    }

    private static void renderFaces(DiscreteVoxelShape shape, SectionPos minSection, int color) {
        shape.forAllFaces((direction, x, y, z) -> {
            Vec3 cornerA = new Vec3((x + minSection.getX()) * 16, (y + minSection.getY()) * 16, (z + minSection.getZ()) * 16);
            Vec3 cornerB = cornerA.add(16.0, 16.0, 16.0);
            Gizmos.rect(cornerA, cornerB, direction, GizmoStyle.fill(color));
        });
    }

    private static void renderEdges(DiscreteVoxelShape shape, SectionPos minSection, int color) {
        shape.forAllEdges((x0, y0, z0, x1, y1, z1) -> Gizmos.line(
                new Vec3((x0 + minSection.getX()) * 16, (y0 + minSection.getY()) * 16, (z0 + minSection.getZ()) * 16),
                new Vec3((x1 + minSection.getX()) * 16, (y1 + minSection.getY()) * 16, (z1 + minSection.getZ()) * 16),
                Argb.opaque(color)), true);
    }

    private static final class SectionData {
        private final DiscreteVoxelShape lightAndBlocksShape;
        private final DiscreteVoxelShape lightShape;
        private final SectionPos minPos;

        private SectionData(LevelLightEngine engine, SectionPos centerPos, int radius, LightLayer lightLayer) {
            int size = radius * 2 + 1;
            lightAndBlocksShape = new BitSetDiscreteVoxelShape(size, size, size);
            lightShape = new BitSetDiscreteVoxelShape(size, size, size);
            for (int z = 0; z < size; z++) {
                for (int y = 0; y < size; y++) {
                    for (int x = 0; x < size; x++) {
                        SectionPos pos = SectionPos.of(centerPos.x() + x - radius, centerPos.y() + y - radius, centerPos.z() + z - radius);
                        String type = engine.getDebugData(lightLayer, pos);
                        if ("0".equals(type)) {
                            lightAndBlocksShape.setFull(x, y, z, true, true);
                            lightShape.setFull(x, y, z, true, true);
                        } else if ("1".equals(type)) {
                            lightShape.setFull(x, y, z, true, true);
                        }
                    }
                }
            }
            minPos = SectionPos.of(centerPos.x() - radius, centerPos.y() - radius, centerPos.z() - radius);
        }
    }
}
