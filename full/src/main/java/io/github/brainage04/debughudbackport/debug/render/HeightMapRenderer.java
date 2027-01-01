package io.github.brainage04.debughudbackport.debug.render;

import java.util.Collections;
import java.util.EnumSet;
import java.util.Map;
import java.util.Set;
import java.util.WeakHashMap;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.util.Mth;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkAccess;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.phys.AABB;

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
        final int centerX = SectionPos.blockToSectionCoord(Mth.floor(camX));
        final int centerZ = SectionPos.blockToSectionCoord(Mth.floor(camZ));
        for (int chunkX = -CHUNK_RADIUS; chunkX <= CHUNK_RADIUS; chunkX++) {
            for (int chunkZ = -CHUNK_RADIUS; chunkZ <= CHUNK_RADIUS; chunkZ++) {
                final ChunkAccess chunk =
                        level.getChunkSource().getChunkNow(centerX + chunkX, centerZ + chunkZ);
                if (chunk == null) {
                    continue;
                }
                if (primedChunks.add(chunk)) {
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
