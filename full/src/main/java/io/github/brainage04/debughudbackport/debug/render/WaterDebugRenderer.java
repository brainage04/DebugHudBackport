package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.FluidTags;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

final class WaterDebugRenderer implements IDebugRenderer {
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
                BlockPos.betweenClosed(pos.offset(-10, -10, -10), pos.offset(10, 10, 10))) {
            final FluidState fluidState = level.getFluidState(blockPos);
            if (fluidState.is(FluidTags.WATER)) {
                final double height = blockPos.getY() + fluidState.getHeight(level, blockPos);
                Gizmos.cuboid(
                        new AABB(
                                blockPos.getX() + 0.01F,
                                blockPos.getY() + 0.01F,
                                blockPos.getZ() + 0.01F,
                                blockPos.getX() + 0.99F,
                                height,
                                blockPos.getZ() + 0.99F),
                        GizmoStyle.fill(Argb.colorFromFloat(0.15F, 0.0F, 1.0F, 0.0F)));
            }
        }
        for (BlockPos blockPos :
                BlockPos.betweenClosed(pos.offset(-10, -10, -10), pos.offset(10, 10, 10))) {
            final FluidState fluidState = level.getFluidState(blockPos);
            if (fluidState.is(FluidTags.WATER)) {
                Gizmos.billboardText(
                        String.valueOf(fluidState.getAmount()),
                        new Vec3(
                                blockPos.getX() + 0.5,
                                blockPos.getY() + fluidState.getHeight(level, blockPos),
                                blockPos.getZ() + 0.5),
                        TextStyle.forColorAndCentered(0xFF000000));
            }
        }
    }
}
