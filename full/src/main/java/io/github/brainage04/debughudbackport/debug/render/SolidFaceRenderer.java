package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.VoxelShape;

final class SolidFaceRenderer implements IDebugRenderer {

    private static final int SEARCH_RADIUS = 6;
    private static final int COLOR = 0x80FF0000;

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final BlockGetter level = Minecraft.getInstance().player.level;
        final BlockPos playerPos = new BlockPos(camX, camY, camZ);
        for (BlockPos blockPos :
                BlockPos.betweenClosed(
                        playerPos.offset(-SEARCH_RADIUS, -SEARCH_RADIUS, -SEARCH_RADIUS),
                        playerPos.offset(SEARCH_RADIUS, SEARCH_RADIUS, SEARCH_RADIUS))) {
            final BlockState blockState = level.getBlockState(blockPos);
            if (!blockState.is(Blocks.AIR)) {
                final VoxelShape shape = blockState.getShape(level, blockPos);
                for (AABB outlineBox : shape.toAabbs()) {
                    final AABB aabb = outlineBox.move(blockPos).inflate(0.002);
                    final Vec3 min = new Vec3(aabb.minX, aabb.minY, aabb.minZ);
                    final Vec3 max = new Vec3(aabb.maxX, aabb.maxY, aabb.maxZ);
                    for (Direction direction :
                            new Direction[] {
                                Direction.WEST,
                                Direction.SOUTH,
                                Direction.EAST,
                                Direction.NORTH,
                                Direction.DOWN,
                                Direction.UP
                            }) {
                        if (blockState.isFaceSturdy(level, blockPos, direction)) {
                            Gizmos.rect(min, max, direction, GizmoStyle.fill(COLOR));
                        }
                    }
                }
            }
        }
    }
}
