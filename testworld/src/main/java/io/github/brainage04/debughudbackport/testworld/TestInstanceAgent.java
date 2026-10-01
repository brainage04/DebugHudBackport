package io.github.brainage04.debughudbackport.testworld;

import java.io.File;
import java.lang.reflect.Method;
import java.util.List;
import java.util.concurrent.CompletableFuture;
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
        });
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
