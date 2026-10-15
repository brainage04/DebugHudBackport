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

/** 26.4's {@code SolidFaceRenderer}: sturdy block faces within 6 blocks, in translucent red. */
final class SolidFaceRenderer implements DebugRenderer {
    private static final int COLOR = 0x80FF0000;

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        BlockGetter level = Minecraft.getInstance().player.level;
        BlockPos playerPos = new BlockPos(camX, camY, camZ);
        for (BlockPos blockPos : BlockPos.betweenClosed(playerPos.offset(-6, -6, -6), playerPos.offset(6, 6, 6))) {
            BlockState blockState = level.getBlockState(blockPos);
            if (!blockState.is(Blocks.AIR)) {
                VoxelShape shape = blockState.getShape(level, blockPos);
                for (AABB outlineBox : shape.toAabbs()) {
                    AABB aabb = outlineBox.move(blockPos).inflate(0.002);
                    Vec3 min = new Vec3(aabb.minX, aabb.minY, aabb.minZ);
                    Vec3 max = new Vec3(aabb.maxX, aabb.maxY, aabb.maxZ);
                    for (Direction direction : new Direction[] {Direction.WEST, Direction.SOUTH, Direction.EAST, Direction.NORTH, Direction.DOWN, Direction.UP}) {
                        if (blockState.isFaceSturdy(level, blockPos, direction)) {
                            Gizmos.rect(min, max, direction, GizmoStyle.fill(COLOR));
                        }
                    }
                }
            }
        }
    }
}
