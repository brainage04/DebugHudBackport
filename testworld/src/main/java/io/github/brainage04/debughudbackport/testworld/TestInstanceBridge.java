package io.github.brainage04.debughudbackport.testworld;

import java.io.BufferedReader;
import java.io.File;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStreamWriter;
import java.io.Writer;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;

/**
 * Lets {@code ./gradlew syncTestInstances} drive a running test instance. It listens on a loopback
 * port, written to {@value #PORT_FILE} in the game directory, for one request line per connection:
 * <ul>
 * <li>{@code where}: answers {@code ok <dimension> <x> <y> <z> <yRot> <xRot>} for the player;</li>
 * <li>{@code run <command>}: runs the command as the player and answers {@code ok}.</li>
 * </ul>
 * Failures answer {@code error <message>}. Plain Java 8, shared by the 1.16.1 mod and the 26.4 agent.
 */
public final class TestInstanceBridge {
    public static final String PORT_FILE = "test-instance-bridge.port";
    private static final long SERVER_TIMEOUT_SECONDS = 5;

    /** The game side. Both methods hand their work to the integrated server thread. */
    public interface Game {
        CompletableFuture<String> where() throws Exception;

        CompletableFuture<?> run(String command) throws Exception;
    }

    private TestInstanceBridge() {
    }

    public static void start(File gameDir, Game game) {
        Thread thread = new Thread(() -> serve(gameDir, game), "DebugHudBackport test instance bridge");
        thread.setDaemon(true);
        thread.start();
    }

    private static void serve(File gameDir, Game game) {
        try (ServerSocket server = new ServerSocket(0, 4, InetAddress.getLoopbackAddress())) {
            File portFile = new File(gameDir, PORT_FILE);
            Files.write(portFile.toPath(), String.valueOf(server.getLocalPort()).getBytes(StandardCharsets.UTF_8));
            portFile.deleteOnExit();
            while (true) {
                try (Socket socket = server.accept()) {
                    handle(socket, game);
                } catch (IOException e) {
                    System.err.println("[DebugHudBackport test instance bridge] " + e);
                }
            }
        } catch (IOException e) {
            System.err.println("[DebugHudBackport test instance bridge] could not start: " + e);
        }
    }

    private static void handle(Socket socket, Game game) throws IOException {
        socket.setSoTimeout(10_000);
        BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        Writer out = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8);
        String request = in.readLine();
        String response;
        try {
            if ("where".equals(request)) {
                response = "ok " + await(game.where());
            } else if (request != null && request.startsWith("run ")) {
                await(game.run(request.substring("run ".length())));
                response = "ok";
            } else {
                response = "error unknown request: " + request;
            }
        } catch (TimeoutException e) {
            response = "error the integrated server did not respond; is the game paused?";
        } catch (ExecutionException e) {
            response = "error " + e.getCause();
        } catch (Exception e) {
            response = "error " + e;
        }
        out.write(response.replace('\n', ' ') + "\n");
        out.flush();
    }

    private static <T> T await(CompletableFuture<T> future) throws Exception {
        return future.get(SERVER_TIMEOUT_SECONDS, TimeUnit.SECONDS);
    }
}
