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
 *
 * <ul>
 *   <li>{@code where}: answers {@code ok <dimension> <x> <y> <z> <yRot> <xRot>} for the player;
 *   <li>{@code run <command>}: runs the command as the player and answers {@code ok};
 *   <li>{@code debug set <id> <alwaysOn|inOverlay|never>}, {@code debug none} (every debug screen
 *       entry to never) and {@code debug profile <default|performance>}: change which debug screen
 *       entries show (the full edition in 1.16.1, vanilla 26.4; other instances answer {@code
 *       error});
 *   <li>{@code overlay <on|off>}: shows or hides the F3 overlay;
 *   <li>{@code screenshot <absolute path.png>}: writes the next completed frame of the main
 *       framebuffer (the game's own image, GUI included) to the file and answers {@code ok} once it
 *       exists;
 *   <li>{@code probe <flags>}: sets {@code -Ddhb.f3probe} ({@link F3Probe}) while the game runs,
 *       empty for none, so one launch can try every way of changing vanilla's F3 lists;
 *   <li>{@code guiscale <n>}: sets the GUI scale option (0 is auto) and resizes the display, to
 *       move the speedrun edition between its boxes and vanilla's text without relaunching (1.16.1
 *       only);
 *   <li>{@code language <code>}: switches the game's language and reopens the open screen, so one
 *       launch can screenshot several translations (1.16.1 only; an error elsewhere);
 *   <li>{@code geometry <absolute path>}: writes the open screen's widgets as JSON, one object per
 *       widget with its type, x, y, width, height and message, plus the screen and window size
 *       (1.16.1 only; an error elsewhere, because the 26.4 agent does not implement it);
 *   <li>{@code f3text <absolute path>}: writes every string the last completed debug overlay frame
 *       drew, one per line as {@code y<TAB>x<TAB>text} in drawing order (1.16.1 only; empty
 *       elsewhere).
 * </ul>
 *
 * Failures answer {@code error <message>}. Plain Java 8, shared by the 1.16.1 mod and the 26.4
 * agent.
 */
public final class TestInstanceBridge {

    private static final int SOCKET_TIMEOUT_MILLIS = 10_000;
    private static final int SERVER_BACKLOG = 4;
    public static final String PORT_FILE = "test-instance-bridge.port";
    private static final long SERVER_TIMEOUT_SECONDS = 5;
    private static final long SCREENSHOT_TIMEOUT_SECONDS = 30;

    public interface IGame {
        CompletableFuture<String> where() throws Exception;

        CompletableFuture<?> run(String command) throws Exception;

        CompletableFuture<?> debugSet(String id, String status) throws Exception;

        CompletableFuture<?> debugNone() throws Exception;

        CompletableFuture<?> debugProfile(String profile) throws Exception;

        CompletableFuture<?> overlay(boolean visible) throws Exception;

        CompletableFuture<?> screenshot(String path) throws Exception;

        default CompletableFuture<?> guiScale(int scale) throws Exception {
            throw new UnsupportedOperationException(
                    "guiscale is only supported in the 1.16.1 instances");
        }

        default CompletableFuture<?> geometry(String path) throws Exception {
            throw new UnsupportedOperationException(
                    "geometry is only supported in the 1.16.1 instances");
        }

        default CompletableFuture<?> language(String code) throws Exception {
            throw new UnsupportedOperationException(
                    "language is only supported in the 1.16.1 instances");
        }
    }

    private TestInstanceBridge() {}

    public static void start(final File gameDir, final IGame game) {
        final Thread thread =
                new Thread(() -> serve(gameDir, game), "DebugHudBackport test instance bridge");
        thread.setDaemon(true);
        thread.start();
    }

    private static void serve(final File gameDir, final IGame game) {
        try (ServerSocket server =
                new ServerSocket(0, SERVER_BACKLOG, InetAddress.getLoopbackAddress())) {
            final File portFile = new File(gameDir, PORT_FILE);
            Files.write(
                    portFile.toPath(),
                    String.valueOf(server.getLocalPort()).getBytes(StandardCharsets.UTF_8));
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

    private static void handle(final Socket socket, final IGame game) throws IOException {
        socket.setSoTimeout(SOCKET_TIMEOUT_MILLIS);
        final BufferedReader in =
                new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
        final Writer out = new OutputStreamWriter(socket.getOutputStream(), StandardCharsets.UTF_8);
        final String request = in.readLine();
        String response;
        try {
            if ("where".equals(request)) {
                response = "ok " + await(game.where(), SERVER_TIMEOUT_SECONDS);
            } else if (request != null && request.startsWith("run ")) {
                await(game.run(request.substring("run ".length())), SERVER_TIMEOUT_SECONDS);
                response = "ok";
            } else if (request != null && request.startsWith("debug set ")) {
                final String[] parts =
                        request.substring("debug set ".length()).trim().split("\\s+");
                if (parts.length != 2) {
                    throw new IllegalArgumentException(
                            "usage: debug set <id> <alwaysOn|inOverlay|never>");
                }
                response = ok(await(game.debugSet(parts[0], parts[1]), SERVER_TIMEOUT_SECONDS));
            } else if ("debug none".equals(request)) {
                response = ok(await(game.debugNone(), SERVER_TIMEOUT_SECONDS));
            } else if (request != null && request.startsWith("debug profile ")) {
                response =
                        ok(
                                await(
                                        game.debugProfile(
                                                request.substring("debug profile ".length())
                                                        .trim()),
                                        SERVER_TIMEOUT_SECONDS));
            } else if ("overlay on".equals(request) || "overlay off".equals(request)) {
                response =
                        ok(
                                await(
                                        game.overlay("overlay on".equals(request)),
                                        SERVER_TIMEOUT_SECONDS));
            } else if ("probe".equals(request)
                    || (request != null && request.startsWith("probe "))) {
                System.setProperty("dhb.f3probe", request.substring("probe".length()).trim());
                response = "ok";
            } else if (request != null && request.startsWith("guiscale ")) {
                response =
                        ok(
                                await(
                                        game.guiScale(
                                                Integer.parseInt(
                                                        request.substring("guiscale ".length())
                                                                .trim())),
                                        SERVER_TIMEOUT_SECONDS));
            } else if (request != null && request.startsWith("language ")) {
                response =
                        ok(
                                await(
                                        game.language(
                                                request.substring("language ".length()).trim()),
                                        SERVER_TIMEOUT_SECONDS));
            } else if (request != null && request.startsWith("geometry ")) {
                await(
                        game.geometry(request.substring("geometry ".length()).trim()),
                        SERVER_TIMEOUT_SECONDS);
                response = "ok";
            } else if (request != null && request.startsWith("f3text ")) {
                Files.write(
                        new File(request.substring("f3text ".length()).trim()).toPath(),
                        F3Probe.lastFrame().getBytes(StandardCharsets.UTF_8));
                response = "ok";
            } else if (request != null && request.startsWith("screenshot ")) {
                response =
                        ok(
                                await(
                                        game.screenshot(
                                                request.substring("screenshot ".length()).trim()),
                                        SCREENSHOT_TIMEOUT_SECONDS));
            } else {
                response = "error unknown request: " + request;
            }
        } catch (TimeoutException e) {
            response = "error the game did not respond in time; is it paused?";
        } catch (ExecutionException e) {
            response = "error " + e.getCause();
        } catch (Exception e) {
            response = "error " + e;
        }
        out.write(response.replace('\n', ' ') + "\n");
        out.flush();
    }

    private static String ok(final Object result) {
        return result instanceof String && !((String) result).isEmpty() ? "ok " + result : "ok";
    }

    private static <T> T await(final CompletableFuture<T> future, final long seconds)
            throws Exception {
        return future.get(seconds, TimeUnit.SECONDS);
    }
}
