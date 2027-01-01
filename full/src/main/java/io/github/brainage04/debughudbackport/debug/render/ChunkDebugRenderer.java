package io.github.brainage04.debughudbackport.debug.render;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientChunkCache;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerChunkCache;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.Nullable;

final class ChunkDebugRenderer implements IDebugRenderer {

    private static final double UPDATE_INTERVAL_NANOS = 3.0E9;
    private static final float LABEL_SCALE = 2.4F;
    private static final int SECTION_SIZE = 16;
    private static final int SECTION_HALF = 8;
    private static final int RADIUS = 12;

    private double lastUpdateTime = Double.MIN_VALUE;
    @Nullable private ChunkData data;

    @Override
    public void emitGizmos(
            final double camX,
            final double camY,
            final double camZ,
            final DebugFrustum frustum,
            final float partialTicks) {
        final Minecraft minecraft = Minecraft.getInstance();
        final double time = Util.getNanos();
        if (time - this.lastUpdateTime > UPDATE_INTERVAL_NANOS) {
            this.lastUpdateTime = time;
            final IntegratedServer server = minecraft.getSingleplayerServer();
            this.data = server != null ? new ChunkData(minecraft, server, camX, camZ) : null;
        }
        if (this.data == null) {
            return;
        }
        final Map<ChunkPos, String> serverData = this.data.serverData.getNow(null);
        final double y = minecraft.gameRenderer.getMainCamera().getPosition().y * 0.85;
        for (Map.Entry<ChunkPos, String> entry : this.data.clientData.entrySet()) {
            final ChunkPos pos = entry.getKey();
            String value = entry.getValue();
            if (serverData != null) {
                value = value + serverData.get(pos);
            }
            int yOffset = 0;
            for (String part : value.split("\n")) {
                Gizmos.billboardText(
                                part,
                                new Vec3(
                                        pos.x * SECTION_SIZE + SECTION_HALF,
                                        y + yOffset,
                                        pos.z * SECTION_SIZE + SECTION_HALF),
                                TextStyle.whiteAndCentered().withScale(LABEL_SCALE))
                        .setAlwaysOnTop();
                yOffset -= 2;
            }
        }
    }

    private static final class ChunkData {
        private final Map<ChunkPos, String> clientData;
        private final CompletableFuture<Map<ChunkPos, String>> serverData;

        private ChunkData(
                final Minecraft minecraft,
                final IntegratedServer server,
                final double camX,
                final double camZ) {
            final ClientLevel clientLevel = minecraft.level;
            final ResourceKey<Level> dimension = clientLevel.dimension();
            final int cx = (int) Math.floor(camX) >> 4;
            final int cz = (int) Math.floor(camZ) >> 4;
            final ImmutableMap.Builder<ChunkPos, String> builder = ImmutableMap.builder();
            final ClientChunkCache clientChunkSource = clientLevel.getChunkSource();
            for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
                for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                    final LevelChunk clientChunk =
                            clientChunkSource.getChunk(x, z, ChunkStatus.FULL, false);
                    String result = "Client: ";
                    if (clientChunk == null) {
                        result = result + "0n/a\n";
                    } else {
                        result = result + (clientChunk.isEmpty() ? " E" : "") + "\n";
                    }
                    builder.put(new ChunkPos(x, z), result);
                }
            }
            this.clientData = builder.build();
            this.serverData =
                    server.submit(
                            () -> {
                                final ServerLevel serverLevel = server.getLevel(dimension);
                                if (serverLevel == null) {
                                    return ImmutableMap.of();
                                }
                                final ImmutableMap.Builder<ChunkPos, String> serverBuilder =
                                        ImmutableMap.builder();
                                final ServerChunkCache serverChunkSource =
                                        serverLevel.getChunkSource();
                                for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
                                    for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                                        final ChunkPos pos = new ChunkPos(x, z);
                                        serverBuilder.put(
                                                pos,
                                                "Server: "
                                                        + serverChunkSource.getChunkDebugData(pos));
                                    }
                                }
                                return serverBuilder.build();
                            });
        }
    }
}
