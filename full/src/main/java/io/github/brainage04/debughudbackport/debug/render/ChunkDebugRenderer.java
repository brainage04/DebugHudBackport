package io.github.brainage04.debughudbackport.debug.render;

import com.google.common.collect.ImmutableMap;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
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

/**
 * 26.4's {@code ChunkDebugRenderer} (visualize_chunks_on_server): per chunk within 12, whether the
 * client has it and the integrated server's ticket level and status, floating above the ground.
 */
final class ChunkDebugRenderer implements DebugRenderer {
    private static final int RADIUS = 12;

    private double lastUpdateTime = Double.MIN_VALUE;
    @Nullable
    private ChunkData data;

    @Override
    public void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks) {
        Minecraft minecraft = Minecraft.getInstance();
        double time = Util.getNanos();
        if (time - lastUpdateTime > 3.0E9) {
            lastUpdateTime = time;
            IntegratedServer server = minecraft.getSingleplayerServer();
            data = server != null ? new ChunkData(minecraft, server, camX, camZ) : null;
        }
        if (data == null) {
            return;
        }
        Map<ChunkPos, String> serverData = data.serverData.getNow(null);
        double y = minecraft.gameRenderer.getMainCamera().getPosition().y * 0.85;
        for (Map.Entry<ChunkPos, String> entry : data.clientData.entrySet()) {
            ChunkPos pos = entry.getKey();
            String value = entry.getValue();
            if (serverData != null) {
                value = value + serverData.get(pos);
            }
            int yOffset = 0;
            for (String part : value.split("\n")) {
                Gizmos.billboardText(part, new Vec3(pos.x * 16 + 8, y + yOffset, pos.z * 16 + 8),
                                TextStyle.whiteAndCentered().withScale(2.4F))
                        .setAlwaysOnTop();
                yOffset -= 2;
            }
        }
    }

    private static final class ChunkData {
        private final Map<ChunkPos, String> clientData;
        private final CompletableFuture<Map<ChunkPos, String>> serverData;

        private ChunkData(Minecraft minecraft, IntegratedServer server, double camX, double camZ) {
            ClientLevel clientLevel = minecraft.level;
            ResourceKey<Level> dimension = clientLevel.dimension();
            int cx = (int) Math.floor(camX) >> 4;
            int cz = (int) Math.floor(camZ) >> 4;
            ImmutableMap.Builder<ChunkPos, String> builder = ImmutableMap.builder();
            ClientChunkCache clientChunkSource = clientLevel.getChunkSource();
            for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
                for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                    LevelChunk clientChunk = clientChunkSource.getChunk(x, z, ChunkStatus.FULL, false);
                    String result = "Client: ";
                    if (clientChunk == null) {
                        result = result + "0n/a\n";
                    } else {
                        result = result + (clientChunk.isEmpty() ? " E" : "") + "\n";
                    }
                    builder.put(new ChunkPos(x, z), result);
                }
            }
            clientData = builder.build();
            serverData = server.submit(() -> {
                ServerLevel serverLevel = server.getLevel(dimension);
                if (serverLevel == null) {
                    return ImmutableMap.of();
                }
                ImmutableMap.Builder<ChunkPos, String> serverBuilder = ImmutableMap.builder();
                ServerChunkCache serverChunkSource = serverLevel.getChunkSource();
                for (int x = cx - RADIUS; x <= cx + RADIUS; x++) {
                    for (int z = cz - RADIUS; z <= cz + RADIUS; z++) {
                        ChunkPos pos = new ChunkPos(x, z);
                        serverBuilder.put(pos, "Server: " + serverChunkSource.getChunkDebugData(pos));
                    }
                }
                return serverBuilder.build();
            });
        }
    }
}
