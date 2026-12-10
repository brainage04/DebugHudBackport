package io.github.brainage04.debughudbackport.debug.render;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

/**
 * 26.4's {@code HeightMapRenderer}: the client's heightmaps in the 5x5 chunks around the camera.
 * 26.4 sends MOTION_BLOCKING_NO_LEAVES to the client and 1.16.1 does not: its client chunks hold
 * that heightmap unfilled, so it is computed from the client's blocks once per chunk instead.
 * Single block changes keep it up to date afterwards, as they do every heightmap of a client chunk;
 * a chunk packet replaces the blocks without touching it, so the chunk is primed again ({@link
 * #chunkReplaced}).
 */
public final class HeightMapRenderer implements IDebugRenderer {

    private static final float QUAD_MINIMUM = 0.25F;
    private static final float QUAD_MAXIMUM = 0.75F;
    private static final float STRONG_CHANNEL = 0.7F;
    private static final float MEDIUM_CHANNEL = 0.5F;
    private static final float WEAK_CHANNEL = 0.3F;
    private static final int CHUNK_RADIUS = 2;
    private static final int CHUNK_SIZE = 16;
    private static final float BOX_HEIGHT = 0.09375F;
    private static final Set<Heightmap.Types> CLIENT_ONLY_IN_26_4 =
            EnumSet.of(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES);

    private static final Set<ChunkAccess> primedChunks =
            Collections.newSetFromMap(new WeakHashMap<>());

    public static void chunkReplaced(final ChunkAccess chunk) {
        primedChunks.remove(chunk);
    }

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final Level level = Minecraft.getInstance().level;
        final BlockPos playerPos = new BlockPos(camX, 0.0, camZ);
        for (int chunkX = -CHUNK_RADIUS; chunkX <= CHUNK_RADIUS; chunkX++) {
            for (int chunkZ = -CHUNK_RADIUS; chunkZ <= CHUNK_RADIUS; chunkZ++) {
                final ChunkAccess chunk =
                        level.getChunk(playerPos.offset(chunkX * 16, 0, chunkZ * 16));
                if (primedChunks.add(chunk)) {
                    // Priming only writes columns that still have a qualifying block, so a column
                    // emptied since the last priming would keep its old height: start from zero.
                    for (Heightmap.Types type : CLIENT_ONLY_IN_26_4) {
                        final Heightmap heightmap = chunk.getOrCreateHeightmapUnprimed(type);
                        heightmap.setRawData(new long[heightmap.getRawData().length]);
                    }
                    Heightmap.primeHeightmaps(chunk, CLIENT_ONLY_IN_26_4);
                }
                for (Map.Entry<Heightmap.Types, Heightmap> heightmapEntry : chunk.getHeightmaps()) {
                    final Heightmap.Types type = heightmapEntry.getKey();
                    final ChunkPos chunkPos = chunk.getPos();
                    final float[] color = color(type);
                    for (int relativeX = 0; relativeX < CHUNK_SIZE; relativeX++) {
                        for (int relativeZ = 0; relativeZ < CHUNK_SIZE; relativeZ++) {
                            final int xx = chunkPos.x * 16 + relativeX;
                            final int zz = chunkPos.z * 16 + relativeZ;
                            final float height =
                                    level.getHeight(type, xx, zz) + type.ordinal() * BOX_HEIGHT;
                            Gizmos.cuboid(
                                    new AABB(
                                            xx + QUAD_MINIMUM,
                                            height,
                                            zz + QUAD_MINIMUM,
                                            xx + QUAD_MAXIMUM,
                                            height + BOX_HEIGHT,
                                            zz + QUAD_MAXIMUM),
                                    GizmoStyle.fill(
                                            Argb.colorFromFloat(
                                                    1.0F, color[0], color[1], color[2])));
                        }
                    }
                }
            }
        }
    }

    private static float[] color(final Heightmap.Types type) {
        switch (type) {
            case WORLD_SURFACE_WG:
                return new float[] {1.0F, 1.0F, 0.0F};
            case OCEAN_FLOOR_WG:
                return new float[] {1.0F, 0.0F, 1.0F};
            case WORLD_SURFACE:
                return new float[] {0.0F, STRONG_CHANNEL, 0.0F};
            case OCEAN_FLOOR:
                return new float[] {0.0F, 0.0F, MEDIUM_CHANNEL};
            case MOTION_BLOCKING:
                return new float[] {0.0F, WEAK_CHANNEL, WEAK_CHANNEL};
            case MOTION_BLOCKING_NO_LEAVES:
            default:
                return new float[] {0.0F, MEDIUM_CHANNEL, MEDIUM_CHANNEL};
        }
    }
}
