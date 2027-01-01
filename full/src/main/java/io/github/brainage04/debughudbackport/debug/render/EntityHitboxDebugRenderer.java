package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class EntityHitboxDebugRenderer implements IDebugRenderer {

    private static final int RIDING_COLOR = 0xFFFFFF00;
    private static final int EYE_LINE_COLOR = 0xFFFF0000;
    private static final int VIEW_VECTOR_COLOR = 0xFF0000FF;
    private static final double RIDING_OFFSET = 0.0625;
    private static final float EYE_LINE_HALF_THICKNESS = 0.01F;
    private static final float DRAGON_PART_RED = 0.25F;
    private static final double CULLING_INFLATE = 0.5;

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!entity.isInvisible()
                    && isVisible(entity, frustum, camX, camY, camZ)
                    && (entity != minecraft.getCameraEntity()
                            || minecraft.options.thirdPersonView != 0)) {
                showHitboxes(entity, partialTicks);
            }
        }
    }

    private static boolean isVisible(
            final Entity entity,
            final DebugFrustum frustum,
            final double camX,
            final double camY,
            final double camZ) {
        if (!entity.shouldRender(camX, camY, camZ)) {
            return false;
        }
        if (entity.noCulling) {
            return true;
        }
        AABB box = entity.getBoundingBoxForCulling().inflate(CULLING_INFLATE);
        if (box.hasNaN() || box.getSize() == 0.0) {
            box =
                    new AABB(
                            entity.getX() - 2.0,
                            entity.getY() - 2.0,
                            entity.getZ() - 2.0,
                            entity.getX() + 2.0,
                            entity.getY() + 2.0,
                            entity.getZ() + 2.0);
        }
        return frustum.isVisible(box);
    }

    static Vec3 position(final Entity entity, final float partialTicks) {
        return new Vec3(
                Mth.lerp(partialTicks, entity.xo, entity.getX()),
                Mth.lerp(partialTicks, entity.yo, entity.getY()),
                Mth.lerp(partialTicks, entity.zo, entity.getZ()));
    }

    private static void showHitboxes(final Entity entity, final float partialTicks) {
        final Vec3 currentPosition = position(entity, partialTicks);
        final Vec3 offset = currentPosition.subtract(entity.position());
        final int mainColor = -1;
        Gizmos.cuboid(entity.getBoundingBox().move(offset), GizmoStyle.stroke(mainColor));
        Gizmos.point(currentPosition, mainColor, 2.0F);
        final Entity vehicle = entity.getVehicle();
        if (vehicle != null) {
            final float width = Math.min(vehicle.getBbWidth(), entity.getBbWidth()) / 2.0F;
            final Vec3 riding =
                    new Vec3(
                                    vehicle.getX(),
                                    vehicle.getY() + vehicle.getPassengersRidingOffset(),
                                    vehicle.getZ())
                            .add(offset);
            Gizmos.cuboid(
                    new AABB(
                            riding.x - width,
                            riding.y,
                            riding.z - width,
                            riding.x + width,
                            riding.y + RIDING_OFFSET,
                            riding.z + width),
                    GizmoStyle.stroke(RIDING_COLOR));
        }
        if (entity instanceof LivingEntity) {
            final AABB bb = entity.getBoundingBox().move(offset);
            Gizmos.cuboid(
                    new AABB(
                            bb.minX,
                            bb.minY + entity.getEyeHeight() - EYE_LINE_HALF_THICKNESS,
                            bb.minZ,
                            bb.maxX,
                            bb.minY + entity.getEyeHeight() + EYE_LINE_HALF_THICKNESS,
                            bb.maxZ),
                    GizmoStyle.stroke(EYE_LINE_COLOR));
        }
        if (entity instanceof EnderDragon) {
            for (EnderDragonPart part : ((EnderDragon) entity).getSubEntities()) {
                final Vec3 partOffset = position(part, partialTicks).subtract(part.position());
                Gizmos.cuboid(
                        part.getBoundingBox().move(partOffset),
                        GizmoStyle.stroke(Argb.colorFromFloat(1.0F, DRAGON_PART_RED, 1.0F, 0.0F)));
            }
        }
        final Vec3 eyePosition = currentPosition.add(0.0, entity.getEyeHeight(), 0.0);
        final Vec3 viewVector = entity.getViewVector(partialTicks);
        Gizmos.arrow(eyePosition, eyePosition.add(viewVector.scale(2.0)), VIEW_VECTOR_COLOR);
    }
}
