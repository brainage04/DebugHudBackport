package io.github.brainage04.debughudbackport.testworld;

import java.util.List;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;

/** Starts the {@link TestInstanceBridge} in the 1.16.1 test instances. */
public final class TestWorldClient implements ClientModInitializer {
    @Override
    public void onInitializeClient() {
        if (System.getProperty("dhb.testworld") == null) {
            return;
        }
        TestInstanceBridge.start(FabricLoader.getInstance().getGameDir().toFile(), new TestInstanceBridge.Game() {
            @Override
            public CompletableFuture<String> where() {
                IntegratedServer server = server();
                return server.submit(() -> {
                    ServerPlayer player = player(server);
                    return player.level.dimension().location() + " " + player.getX() + " " + player.getY() + " "
                            + player.getZ() + " " + player.yRot + " " + player.xRot;
                });
            }

            @Override
            public CompletableFuture<?> run(String command) {
                IntegratedServer server = server();
                return server.submit(() -> server.getCommands().performCommand(player(server).createCommandSourceStack(), command));
            }
        });
    }

    private static IntegratedServer server() {
        IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            throw new IllegalStateException("not in a singleplayer world");
        }
        return server;
    }

    private static ServerPlayer player(IntegratedServer server) {
        List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            throw new IllegalStateException("no player in the world");
        }
        return players.get(0);
    }
}
