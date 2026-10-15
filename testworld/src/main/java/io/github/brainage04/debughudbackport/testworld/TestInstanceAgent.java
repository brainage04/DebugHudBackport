package io.github.brainage04.debughudbackport.testworld;

import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;

/**
 * Java agent ({@code -javaagent:<jar>=<gameDir>}) that starts the {@link TestInstanceBridge} in the
 * vanilla 26.4 test instance. 26.x is not obfuscated, so the game is reached by name, with
 * reflection; nothing is transformed. It never touches 1.16.1 classes.
 */
public final class TestInstanceAgent {
    private TestInstanceAgent() {
    }

    public static void premain(String gameDir) {
        TestInstanceBridge.start(new File(gameDir), new TestInstanceBridge.Game() {
            @Override
            public CompletableFuture<String> where() throws Exception {
                Object server = server();
                return submit(server, () -> {
                    Object player = player(server);
                    Object dimension = call(call(call(player, "level"), "dimension"), "identifier");
                    return dimension + " " + call(player, "getX") + " " + call(player, "getY") + " " + call(player, "getZ")
                            + " " + call(player, "getYRot") + " " + call(player, "getXRot");
                });
            }

            @Override
            public CompletableFuture<?> run(String command) throws Exception {
                Object server = server();
                return submit(server, () -> call(call(server, "getCommands"), "performPrefixedCommand",
                        call(player(server), "createCommandSourceStack"), command));
            }

            @Override
            public CompletableFuture<?> debugSet(String id, String status) throws Exception {
                return onClient(() -> {
                    setStatus(identifier(id), status);
                    return "";
                });
            }

            @Override
            public CompletableFuture<?> debugNone() throws Exception {
                return onClient(() -> {
                    for (Object id : entryIds()) {
                        setStatus(id, "never");
                    }
                    return "";
                });
            }

            @Override
            public CompletableFuture<?> debugProfile(String profile) throws Exception {
                return onClient(() -> {
                    Object value = constant(DEBUG + "DebugScreenProfile", profile);
                    Object list = entryList();
                    call(list, "loadProfile", value);
                    call(list, "save");
                    return "";
                });
            }

            @Override
            public CompletableFuture<?> overlay(boolean visible) throws Exception {
                return onClient(() -> {
                    call(entryList(), "setOverlayVisible", visible);
                    return "";
                });
            }

            @Override
            public CompletableFuture<?> screenshot(String path) throws Exception {
                CompletableFuture<Object> done = new CompletableFuture<>();
                CompletableFuture<?> queued = onClient(() -> {
                    Object minecraft = minecraft();
                    Object target = call(minecraft.getClass().getField("gameRenderer").get(minecraft), "mainRenderTarget");
                    Class<?> screenshot = Class.forName("net.minecraft.client.Screenshot");
                    // The previous frame (the main target is untouched until this frame renders); the image
                    // arrives a few frames later, when the GPU has copied it.
                    screenshot.getMethod("takeScreenshot", renderTargetClass(), Consumer.class)
                            .invoke(null, target, (Consumer<Object>) image -> {
                                try {
                                    File file = new File(path);
                                    Files.createDirectories(file.getAbsoluteFile().getParentFile().toPath());
                                    image.getClass().getMethod("writeToFile", Path.class).invoke(image, file.toPath());
                                    done.complete("");
                                } catch (Throwable throwable) {
                                    done.completeExceptionally(throwable);
                                } finally {
                                    try {
                                        call(image, "close");
                                    } catch (Exception ignored) {
                                        // already written
                                    }
                                }
                            });
                    return "";
                });
                queued.whenComplete((result, error) -> {
                    if (error != null) {
                        done.completeExceptionally(error);
                    }
                });
                return done;
            }
        });
    }

    private static final String DEBUG = "net.minecraft.client.gui.components.debug.";

    private static Class<?> renderTargetClass() throws ClassNotFoundException {
        return Class.forName("com.mojang.blaze3d.pipeline.RenderTarget");
    }

    private static Object minecraft() throws Exception {
        return Class.forName("net.minecraft.client.Minecraft").getMethod("getInstance").invoke(null);
    }

    /** Minecraft.debugEntries, the game's DebugScreenEntryList. */
    private static Object entryList() throws Exception {
        Object minecraft = minecraft();
        return minecraft.getClass().getField("debugEntries").get(minecraft);
    }

    private static Object identifier(String id) throws Exception {
        return Class.forName("net.minecraft.resources.Identifier").getMethod("parse", String.class).invoke(null, id);
    }

    private static Set<?> entryIds() throws Exception {
        return ((Map<?, ?>) Class.forName(DEBUG + "DebugScreenEntries").getMethod("allEntries").invoke(null)).keySet();
    }

    /** The enum constant of {@code className} whose serialized name (alwaysOn, default, ...) is {@code name}. */
    private static Object constant(String className, String name) throws Exception {
        for (Object value : Class.forName(className).getEnumConstants()) {
            if (name.equals(call(value, "getSerializedName"))) {
                return value;
            }
        }
        throw new IllegalArgumentException("unknown " + className.substring(className.lastIndexOf('.') + 1) + " " + name);
    }

    private static void setStatus(Object id, String status) throws Exception {
        call(entryList(), "setStatus", id, constant(DEBUG + "DebugScreenEntryStatus", status));
    }

    /** Runs the task on the client (render) thread at the next opportunity. */
    private static CompletableFuture<Object> onClient(ServerTask task) throws Exception {
        CompletableFuture<Object> future = new CompletableFuture<>();
        Runnable runnable = () -> {
            try {
                future.complete(task.run());
            } catch (Throwable throwable) {
                future.completeExceptionally(throwable instanceof InvocationTargetException && throwable.getCause() != null
                        ? throwable.getCause() : throwable);
            }
        };
        Object minecraft = minecraft();
        minecraft.getClass().getMethod("execute", Runnable.class).invoke(minecraft, runnable);
        return future;
    }

    private static Object server() throws Exception {
        Object minecraft = Class.forName("net.minecraft.client.Minecraft").getMethod("getInstance").invoke(null);
        Object server = call(minecraft, "getSingleplayerServer");
        if (server == null) {
            throw new IllegalStateException("not in a singleplayer world");
        }
        return server;
    }

    private static Object player(Object server) throws Exception {
        List<?> players = (List<?>) call(call(server, "getPlayerList"), "getPlayers");
        if (players.isEmpty()) {
            throw new IllegalStateException("no player in the world");
        }
        return players.get(0);
    }

    private interface ServerTask {
        Object run() throws Exception;
    }

    @SuppressWarnings("unchecked")
    private static <T> CompletableFuture<T> submit(Object server, ServerTask task) throws Exception {
        Supplier<Object> supplier = () -> {
            try {
                return task.run();
            } catch (RuntimeException e) {
                throw e;
            } catch (Exception e) {
                throw new IllegalStateException(e);
            }
        };
        return (CompletableFuture<T>) server.getClass().getMethod("submit", Supplier.class).invoke(server, supplier);
    }

    /** Calls the public method {@code name} that takes {@code args.length} arguments. */
    private static Object call(Object target, String name, Object... args) throws Exception {
        for (Method method : target.getClass().getMethods()) {
            if (method.getName().equals(name) && method.getParameterCount() == args.length) {
                return method.invoke(target, args);
            }
        }
        throw new NoSuchMethodException(target.getClass().getName() + "." + name);
    }
}
