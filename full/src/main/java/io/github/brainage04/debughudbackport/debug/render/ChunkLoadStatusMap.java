package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.screens.LevelLoadingScreen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ChunkHolder;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkStatus;
import org.jetbrains.annotations.Nullable;

public final class ChunkLoadStatusMap {

    private static final int CENTER_COLOR = 0xFFFF0000;
    private static final int OPAQUE_ALPHA_MASK = 0xFF000000;

    /**
     * 26.4 shows 16 chunks plus the full-chunk generation radius around the player; that radius is
     * 11 in both versions (1.16.1's {@code ChunkStatus.maxDistance()}).
     */
    private static final int RADIUS = 16 + ChunkStatus.maxDistance();

    private static final int SIZE = 4;
    private static final int MARGIN = 1;

    @Nullable private static CompletableFuture<ChunkStatus[][]> pending;
    @Nullable private static ChunkStatus[][] statuses;

    private ChunkLoadStatusMap() {}

    public static void render(final PoseStack poseStack, final int xCenter, final int yCenter) {
        final Minecraft minecraft = Minecraft.getInstance();
        final IntegratedServer server = minecraft.getSingleplayerServer();
        if (server == null || minecraft.player == null) {
            // A future submitted to a stopped server may never finish, and its map is stale.
            pending = null;
            statuses = null;
            return;
        }
        if (pending == null || pending.isDone()) {
            if (pending != null) {
                statuses = pending.getNow(null);
            }
            final ResourceKey<Level> dimension = minecraft.player.level.dimension();
            final ChunkPos center = new ChunkPos(minecraft.player.blockPosition());
            pending = server.submit(() -> collect(server, dimension, center));
        }
        if (statuses == null) {
            return;
        }
        final int width = SIZE + MARGIN;
        final int diameter = RADIUS * 2 + 1;
        final int totalWidth = diameter * width - MARGIN;
        final int xStart = xCenter - totalWidth / 2;
        final int yStart = yCenter - totalWidth / 2;
        final int centerWidth = width / 2 + 1;
        GuiComponent.fill(
                poseStack,
                xCenter - centerWidth,
                yCenter - centerWidth,
                xCenter + centerWidth,
                yCenter + centerWidth,
                CENTER_COLOR);
        for (int x = 0; x < diameter; x++) {
            for (int z = 0; z < diameter; z++) {
                final ChunkStatus status = statuses[x][z];
                final int xCellStart = xStart + x * width;
                final int yCellStart = yStart + z * width;
                GuiComponent.fill(
                        poseStack,
                        xCellStart,
                        yCellStart,
                        xCellStart + SIZE,
                        yCellStart + SIZE,
                        LevelLoadingScreen.COLORS.getInt(status) | OPAQUE_ALPHA_MASK);
            }
        }
    }

    private static ChunkStatus[][] collect(
            final IntegratedServer server,
            final ResourceKey<Level> dimension,
            final ChunkPos center) {
        final int diameter = RADIUS * 2 + 1;
        final ChunkStatus[][] result = new ChunkStatus[diameter][diameter];
        final ServerLevel level = server.getLevel(dimension);
        if (level == null) {
            return result;
        }
        for (int x = 0; x < diameter; x++) {
            for (int z = 0; z < diameter; z++) {
                final long pos = ChunkPos.asLong(center.x + x - RADIUS, center.z + z - RADIUS);
                final ChunkHolder holder =
                        level.getChunkSource().chunkMap.getVisibleChunkIfPresent(pos);
                result[x][z] = holder == null ? null : holder.getLastAvailableStatus();
            }
        }
        return result;
    }
}
