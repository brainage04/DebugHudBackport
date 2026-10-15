package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.Minecraft;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.boss.EnderDragonPart;
import net.minecraft.world.entity.boss.enderdragon.EnderDragon;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** 26.4's {@code EntityHitboxDebugRenderer} (F3+B), replacing 1.16.1's hitboxes. */
final class EntityHitboxDebugRenderer implements DebugRenderer {
    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null) {
            return;
        }
        for (Entity entity : minecraft.level.entitiesForRendering()) {
            if (!entity.isInvisible()
                    && isVisible(entity, frustum, camX, camY, camZ)
                    && (entity != minecraft.getCameraEntity() || minecraft.options.thirdPersonView != 0)) {
                showHitboxes(entity, partialTicks);
            }
        }
    }

    /** 1.16.1's {@code EntityRenderer.shouldRender}, against the debug frustum. */
    private static boolean isVisible(Entity entity, DebugFrustum frustum, double camX, double camY, double camZ) {
        if (!entity.shouldRender(camX, camY, camZ)) {
            return false;
        }
        if (entity.noCulling) {
            return true;
        }
        AABB box = entity.getBoundingBoxForCulling().inflate(0.5);
        if (box.hasNaN() || box.getSize() == 0.0) {
            box = new AABB(entity.getX() - 2.0, entity.getY() - 2.0, entity.getZ() - 2.0, entity.getX() + 2.0, entity.getY() + 2.0, entity.getZ() + 2.0);
        }
        return frustum.isVisible(box);
    }

    static Vec3 position(Entity entity, float partialTicks) {
        return new Vec3(
                Mth.lerp(partialTicks, entity.xo, entity.getX()),
                Mth.lerp(partialTicks, entity.yo, entity.getY()),
                Mth.lerp(partialTicks, entity.zo, entity.getZ()));
    }

    private static void showHitboxes(Entity entity, float partialTicks) {
        Vec3 currentPosition = position(entity, partialTicks);
        Vec3 offset = currentPosition.subtract(entity.position());
        int mainColor = -1;
        Gizmos.cuboid(entity.getBoundingBox().move(offset), GizmoStyle.stroke(mainColor));
        Gizmos.point(currentPosition, mainColor, 2.0F);
        Entity vehicle = entity.getVehicle();
        if (vehicle != null) {
            float width = Math.min(vehicle.getBbWidth(), entity.getBbWidth()) / 2.0F;
            Vec3 riding = new Vec3(vehicle.getX(), vehicle.getY() + vehicle.getPassengersRidingOffset(), vehicle.getZ()).add(offset);
            Gizmos.cuboid(new AABB(riding.x - width, riding.y, riding.z - width, riding.x + width, riding.y + 0.0625, riding.z + width),
                    GizmoStyle.stroke(0xFFFFFF00));
        }
        if (entity instanceof LivingEntity) {
            AABB bb = entity.getBoundingBox().move(offset);
            Gizmos.cuboid(
                    new AABB(bb.minX, bb.minY + entity.getEyeHeight() - 0.01F, bb.minZ, bb.maxX, bb.minY + entity.getEyeHeight() + 0.01F, bb.maxZ),
                    GizmoStyle.stroke(0xFFFF0000));
        }
        if (entity instanceof EnderDragon) {
            for (EnderDragonPart part : ((EnderDragon) entity).getSubEntities()) {
                Vec3 partOffset = position(part, partialTicks).subtract(part.position());
                Gizmos.cuboid(part.getBoundingBox().move(partOffset), GizmoStyle.stroke(Argb.colorFromFloat(1.0F, 0.25F, 1.0F, 0.0F)));
            }
        }
        Vec3 eyePosition = currentPosition.add(0.0, entity.getEyeHeight(), 0.0);
        Vec3 viewVector = entity.getViewVector(partialTicks);
        Gizmos.arrow(eyePosition, eyePosition.add(viewVector.scale(2.0)), 0xFF0000FF);
    }
}
