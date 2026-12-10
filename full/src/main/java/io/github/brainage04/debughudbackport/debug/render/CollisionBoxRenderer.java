package io.github.brainage04.debughudbackport.debug.render;

import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.VoxelShape;

final class CollisionBoxRenderer implements IDebugRenderer {
    private double lastUpdateTime = Double.MIN_VALUE;
    private List<VoxelShape> shapes = Collections.emptyList();

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final double time = Util.getNanos();
        if (time - this.lastUpdateTime > 1.0E8) {
            this.lastUpdateTime = time;
            final Entity cameraEntity = Minecraft.getInstance().getCameraEntity();
            this.shapes =
                    cameraEntity
                            .level
                            .getCollisions(
                                    cameraEntity,
                                    cameraEntity.getBoundingBox().inflate(6.0),
                                    entity -> true)
                            .collect(Collectors.toList());
        }
        final GizmoStyle style = GizmoStyle.stroke(-1);
        for (VoxelShape shape : this.shapes) {
            for (AABB aabb : shape.toAabbs()) {
                Gizmos.cuboid(aabb, style);
            }
        }
    }
}
