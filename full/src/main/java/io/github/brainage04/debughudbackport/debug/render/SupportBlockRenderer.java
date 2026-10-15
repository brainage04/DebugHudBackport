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
 * for others) and, in cyan, the block 1.16.1-style logic would use when it differs. 1.16.1
 * entities do not track a supporting block, so it is worked out here the way 26.4's
 * {@code Entity.checkSupportingBlock} does: the colliding block under the feet nearest the
 * entity's position.
 */
final class SupportBlockRenderer implements DebugRenderer {
    private double lastUpdateTime = Double.MIN_VALUE;
    private List<Entity> surroundEntities = Collections.emptyList();

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        double time = Util.getNanos();
        if (time - lastUpdateTime > 1.0E8) {
            lastUpdateTime = time;
            Entity cameraEntity = minecraft.getCameraEntity();
            surroundEntities = cameraEntity.level.getEntities(cameraEntity, cameraEntity.getBoundingBox().inflate(16.0));
        }
        Player player = minecraft.player;
        if (player != null) {
            drawHighlights(player, () -> 0.0, 0xFFFF0000);
        }
        for (Entity entity : surroundEntities) {
            if (entity != player && !entity.isInvisible()) {
                drawHighlights(entity, () -> bias(entity), 0xFF00FF00);
            }
        }
    }

    private static void drawHighlights(Entity entity, DoubleSupplier biasGetter, int color) {
        Optional<BlockPos> supporting = supportingBlock(entity);
        if (!supporting.isPresent()) {
            return;
        }
        double bias = biasGetter.getAsDouble();
        BlockPos supportingBlock = supporting.get();
        highlightPosition(entity.level, supportingBlock, 0.02 + bias, color);
        BlockPos effect = onPosLegacy(entity, supportingBlock);
        if (!effect.equals(supportingBlock)) {
            highlightPosition(entity.level, effect, 0.04 + bias, 0xFF00FFFF);
        }
    }

    /** 26.4's {@code Entity.checkSupportingBlock} with {@code CollisionGetter.findSupportingBlock}. */
    static Optional<BlockPos> supportingBlock(Entity entity) {
        if (!entity.isOnGround()) {
            return Optional.empty();
        }
        AABB box = entity.getBoundingBox();
        AABB testArea = new AABB(box.minX, box.minY - 1.0E-6, box.minZ, box.maxX, box.minY, box.maxZ);
        VoxelShape testShape = Shapes.create(testArea);
        Level level = entity.level;
        CollisionContext context = CollisionContext.of(entity);
        BlockPos mainSupport = null;
        double mainSupportDistance = Double.MAX_VALUE;
        int minX = Mth.floor(testArea.minX - 1.0E-7) - 1;
        int maxX = Mth.floor(testArea.maxX + 1.0E-7) + 1;
        int minY = Mth.floor(testArea.minY - 1.0E-7) - 1;
        int maxY = Mth.floor(testArea.maxY + 1.0E-7) + 1;
        int minZ = Mth.floor(testArea.minZ - 1.0E-7) - 1;
        int maxZ = Mth.floor(testArea.maxZ + 1.0E-7) + 1;
        for (BlockPos pos : BlockPos.betweenClosed(minX, minY, minZ, maxX, maxY, maxZ)) {
            BlockState state = level.getBlockState(pos);
            VoxelShape shape = state.getCollisionShape(level, pos, context);
            if (shape.isEmpty() || !Shapes.joinIsNotEmpty(shape.move(pos.getX(), pos.getY(), pos.getZ()), testShape, BooleanOp.AND)) {
                continue;
            }
            double dx = pos.getX() + 0.5 - entity.getX();
            double dy = pos.getY() + 0.5 - entity.getY();
            double dz = pos.getZ() + 0.5 - entity.getZ();
            double distance = dx * dx + dy * dy + dz * dz;
            if (distance < mainSupportDistance || distance == mainSupportDistance && (mainSupport == null || mainSupport.compareTo(pos) < 0)) {
                mainSupport = pos.immutable();
                mainSupportDistance = distance;
            }
        }
        return Optional.ofNullable(mainSupport);
    }

    /** 26.4's {@code Entity.getOnPosLegacy} given the supporting block. */
    private static BlockPos onPosLegacy(Entity entity, BlockPos supporting) {
        BlockState belowState = entity.level.getBlockState(supporting);
        if (belowState.is(BlockTags.FENCES) || belowState.is(BlockTags.WALLS) || belowState.getBlock() instanceof FenceGateBlock) {
            return supporting;
        }
        return new BlockPos(supporting.getX(), Mth.floor(entity.getY() - 0.2F), supporting.getZ());
    }

    private static double bias(Entity entity) {
        return 0.02 * (String.valueOf(entity.getId() + 0.132453657).hashCode() % 1000) / 1000.0;
    }

    private static void highlightPosition(Level level, BlockPos pos, double offset, int color) {
        double fromX = pos.getX() - 2.0 * offset;
        double fromY = pos.getY() - 2.0 * offset;
        double fromZ = pos.getZ() - 2.0 * offset;
        double toX = fromX + 1.0 + 4.0 * offset;
        double toY = fromY + 1.0 + 4.0 * offset;
        double toZ = fromZ + 1.0 + 4.0 * offset;
        Gizmos.cuboid(new AABB(fromX, fromY, fromZ, toX, toY, toZ), GizmoStyle.stroke(Argb.color(0.4F, color)));
        VoxelShape shape = level.getBlockState(pos).getCollisionShape(level, pos, CollisionContext.empty()).move(pos.getX(), pos.getY(), pos.getZ());
        GizmoStyle style = GizmoStyle.stroke(color);
        for (AABB aabb : shape.toAabbs()) {
            Gizmos.cuboid(aabb, style);
        }
    }
}
