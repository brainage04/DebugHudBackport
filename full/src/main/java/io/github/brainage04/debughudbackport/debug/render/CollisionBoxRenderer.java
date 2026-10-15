package io.github.brainage04.debughudbackport.debug.render;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

/** 26.4's {@code CollisionBoxRenderer}: collision shapes within 6 blocks, refreshed every 0.1 s. */
final class CollisionBoxRenderer implements DebugRenderer {
    private double lastUpdateTime = Double.MIN_VALUE;
    private List<VoxelShape> shapes = Collections.emptyList();

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        double time = Util.getNanos();
        if (time - lastUpdateTime > 1.0E8) {
            lastUpdateTime = time;
            Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
            shapes = cameraEntity.level.getCollisions(cameraEntity, cameraEntity.getBoundingBox().inflate(6.0), entity -> true)
                    .collect(Collectors.toList());
        }
        GizmoStyle style = GizmoStyle.stroke(-1);
        for (VoxelShape shape : shapes) {
            for (AABB aabb : shape.toAabbs()) {
                Gizmos.cuboid(aabb, style);
            }
        }
    }
}
