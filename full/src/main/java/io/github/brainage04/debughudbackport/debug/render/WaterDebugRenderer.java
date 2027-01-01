package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class WaterDebugRenderer implements IDebugRenderer {

    private static final int LABEL_COLOR = 0xFF000000;
    private static final float FACE_MINIMUM = 0.01F;
    private static final float FACE_MAXIMUM = 0.99F;
    private static final float FILL_ALPHA = 0.15F;
    private static final int SEARCH_RADIUS = 10;
    private static final double HALF_BLOCK = 0.5;

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final Minecraft minecraft = Minecraft.getInstance();
        final BlockPos pos = minecraft.player.blockPosition();
        final Level level = minecraft.player.level;
        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        pos.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                        pos.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            final FluidState fluidState = level.getFluidState(blockPos);
            if (fluidState.is(FluidTags.WATER)) {
                final double height = blockPos.getY() + fluidState.getHeight(level, blockPos);
                Gizmos.cuboid(
                        new AABB(
                                blockPos.getX() + FACE_MINIMUM,
                                blockPos.getY() + FACE_MINIMUM,
                                blockPos.getZ() + FACE_MINIMUM,
                                blockPos.getX() + FACE_MAXIMUM,
                                height,
                                blockPos.getZ() + FACE_MAXIMUM),
                        GizmoStyle.fill(Argb.colorFromFloat(FILL_ALPHA, 0.0F, 1.0F, 0.0F)));
            }
        }
        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        pos.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                        pos.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            final FluidState fluidState = level.getFluidState(blockPos);
            if (fluidState.is(FluidTags.WATER)) {
                Gizmos.billboardText(
                        String.valueOf(fluidState.getAmount()),
                        new Vec3(
                                blockPos.getX() + HALF_BLOCK,
                                blockPos.getY() + fluidState.getHeight(level, blockPos),
                                blockPos.getZ() + HALF_BLOCK),
                        TextStyle.forColorAndCentered(LABEL_COLOR));
            }
        }
    }
}
