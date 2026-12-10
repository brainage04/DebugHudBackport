package io.github.brainage04.debughudbackport.debug.render;

import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.function.DoubleSupplier;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.tags.BlockTags;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.FenceGateBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.shapes.BooleanOp;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.Shapes;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * 26.4's {@code SupportBlockRenderer}: the block each entity stands on (red for the player, green
 * for others) and, in cyan, the block 1.16.1-style logic would use when it differs. 1.16.1 entities
 * do not track a supporting block, so it is worked out here the way 26.4's {@code
 * Entity.checkSupportingBlock} does: the colliding block under the feet nearest the entity's
 * position.
 */
final class SupportBlockRenderer implements IDebugRenderer {
    private double lastUpdateTime = Double.MIN_VALUE;
    private List<Entity> surroundEntities = Collections.emptyList();

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final Minecraft minecraft = Minecraft.getInstance();
        final double time = Util.getNanos();
        if (time - this.lastUpdateTime > 1.0E8) {
            this.lastUpdateTime = time;
            final Entity cameraEntity = minecraft.getCameraEntity();
            this.surroundEntities =
                    cameraEntity.level.getEntities(
                            cameraEntity, cameraEntity.getBoundingBox().inflate(16.0));
        }
        final Player player = minecraft.player;
        if (player != null) {
            drawHighlights(player, () -> 0.0, 0xFFFF0000);
        }
        for (Entity entity : this.surroundEntities) {
            if (entity != player && !entity.isInvisible()) {
                drawHighlights(entity, () -> bias(entity), 0xFF00FF00);
            }
        }
    }

    private static void drawHighlights(
            final Entity entity, final DoubleSupplier biasGetter, final int color) {
        final Optional<BlockPos> supporting = supportingBlock(entity);
        if (!supporting.isPresent()) {
            return;
        }
        final double bias = biasGetter.getAsDouble();
        final BlockPos supportingBlock = supporting.get();
        highlightPosition(entity.level, supportingBlock, 0.02 + bias, color);
        final BlockPos effect = onPosLegacy(entity, supportingBlock);
        if (!effect.equals(supportingBlock)) {
            highlightPosition(entity.level, effect, 0.04 + bias, 0xFF00FFFF);
        }
    }

    static Optional<BlockPos> supportingBlock(final Entity entity) {
        if (!entity.isOnGround()) {
            return Optional.empty();
        }
        final AABB box = entity.getBoundingBox();
        final AABB testArea =
                new AABB(box.minX, box.minY - 1.0E-6, box.minZ, box.maxX, box.minY, box.maxZ);
        final VoxelShape testShape = Shapes.create(testArea);
        final Level level = entity.level;
        final CollisionContext context = CollisionContext.of(entity);
        BlockPos mainSupport = null;
        double mainSupportDistance = Double.MAX_VALUE;
        final int minX = Mth.floor(testArea.minX - 1.0E-7) - 1;
        final int maxX = Mth.floor(testArea.maxX + 1.0E-7) + 1;
        final int minY = Mth.floor(testArea.minY - 1.0E-7) - 1;
        final int maxY = Mth.floor(testArea.maxY + 1.0E-7) + 1;
        final int minZ = Mth.floor(testArea.minZ - 1.0E-7) - 1;
        final int maxZ = Mth.floor(testArea.maxZ + 1.0E-7) + 1;
        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            final BlockState state = level.getBlockState(pos);
            final VoxelShape shape = state.getCollisionShape(level, pos, context);
            if (shape.isEmpty()
                    || !Shapes.joinIsNotEmpty(
                            shape.move(pos.getX(), pos.getY(), pos.getZ()),
                            testShape,
                            BooleanOp.AND)) {
                continue;
            }
            final double dx = pos.getX() + 0.5 - entity.getX();
            final double dy = pos.getY() + 0.5 - entity.getY();
            final double dz = pos.getZ() + 0.5 - entity.getZ();
            final double distance = dx * dx + dy * dy + dz * dz;
            if (distance < mainSupportDistance
                    || distance == mainSupportDistance
                            && (mainSupport == null || mainSupport.compareTo(pos) < 0)) {
                mainSupport = pos.immutable();
                mainSupportDistance = distance;
            }
        }
        return Optional.ofNullable(mainSupport);
    }

    private static BlockPos onPosLegacy(final Entity entity, final BlockPos supporting) {
        final BlockState belowState = entity.level.getBlockState(supporting);
        if (belowState.is(BlockTags.FENCES)
                || belowState.is(BlockTags.WALLS)
                || belowState.getBlock() instanceof FenceGateBlock) {
            return supporting;
        }
        return new BlockPos(supporting.getX(), Mth.floor(entity.getY() - 0.2F), supporting.getZ());
    }

    private static double bias(final Entity entity) {
        return 0.02 * (String.valueOf(entity.getId() + 0.132453657).hashCode() % 1000) / 1000.0;
    }

    private static void highlightPosition(
            final Level level, final BlockPos pos, final double offset, final int color) {
        final double fromX = pos.getX() - 2.0 * offset;
        final double fromY = pos.getY() - 2.0 * offset;
        final double fromZ = pos.getZ() - 2.0 * offset;
        final double toX = fromX + 1.0 + 4.0 * offset;
        final double toY = fromY + 1.0 + 4.0 * offset;
        final double toZ = fromZ + 1.0 + 4.0 * offset;
        Gizmos.cuboid(
                new AABB(fromX, fromY, fromZ, toX, toY, toZ),
                GizmoStyle.stroke(Argb.color(0.4F, color)));
        final VoxelShape shape =
                level.getBlockState(pos)
                        .getCollisionShape(level, pos, CollisionContext.empty())
                        .move(pos.getX(), pos.getY(), pos.getZ());
        final GizmoStyle style = GizmoStyle.stroke(color);
        for (AABB aabb : shape.toAabbs()) {
            Gizmos.cuboid(aabb, style);
        }
    }
}
