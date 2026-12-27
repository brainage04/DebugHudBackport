package io.github.brainage04.debughudbackport.testworld;

import com.mojang.blaze3d.pipeline.RenderTarget;
import com.mojang.blaze3d.platform.NativeImage;
import com.mojang.blaze3d.systems.RenderSystem;
import java.io.File;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.CompletableFuture;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Screenshot;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerPlayer;

public final class TestWorldClient implements ClientModInitializer {

    private static final int FIRST_PRINTABLE_CHAR = 0x20;
    private static final String FULL_PACKAGE = "io.github.brainage04.debughudbackport.";

    @Override
    public void onInitializeClient() {
        if (System.getProperty("dhb.testworld") == null) {
            return;
        }
        TestInstanceBridge.start(
                FabricLoader.getInstance().getGameDir().toFile(),
                new TestInstanceBridge.IGame() {
                    @Override
                    public CompletableFuture<String> where() {
                        final IntegratedServer server = server();
                        return server.submit(
                                () -> {
                                    final ServerPlayer player = player(server);
                                    return player.level.dimension().location()
                                            + " "
                                            + player.getX()
                                            + " "
                                            + player.getY()
                                            + " "
                                            + player.getZ()
                                            + " "
                                            + player.yRot
                                            + " "
                                            + player.xRot;
                                });
                    }

                    @Override
                    public CompletableFuture<?> run(final String command) {
                        final IntegratedServer server = server();
                        return server.submit(
                                () ->
                                        server.getCommands()
                                                .performCommand(
                                                        player(server).createCommandSourceStack(),
                                                        command));
                    }

                    @Override
                    public CompletableFuture<?> debugSet(final String id, final String status) {
                        return onClient(
                                () -> {
                                    final ResourceLocation location = new ResourceLocation(id);
                                    if (!entryIds().contains(location)) {
                                        return "unregistered";
                                    }
                                    setStatus(location, status);
                                    return "";
                                });
                    }

                    @Override
                    public CompletableFuture<?> debugNone() {
                        return onClient(
                                () -> {
                                    for (ResourceLocation id : entryIds()) {
                                        setStatus(id, "never");
                                    }
                                    return "";
                                });
                    }

                    @Override
                    public CompletableFuture<?> debugProfile(final String profile) {
                        return onClient(
                                () -> {
                                    final Object list = entryList();
                                    final Class<?> profileClass =
                                            Class.forName(
                                                    FULL_PACKAGE + "debug.EnumDebugScreenProfile");
                                    final Object value =
                                            profileClass
                                                    .getMethod("bySerializedName", String.class)
                                                    .invoke(null, profile);
                                    if (value == null) {
                                        throw new IllegalArgumentException(
                                                "unknown debug profile " + profile);
                                    }
                                    list.getClass()
                                            .getMethod("loadProfile", profileClass)
                                            .invoke(list, value);
                                    list.getClass().getMethod("save").invoke(list);
                                    return "";
                                });
                    }

                    @Override
                    public CompletableFuture<?> overlay(final boolean visible) {
                        return onClient(
                                () -> {
                                    Minecraft.getInstance().options.renderDebug = visible;
                                    return "";
                                });
                    }

                    @Override
                    public CompletableFuture<?> screenshot(final String path) {
                        final CompletableFuture<String> done = new CompletableFuture<>();
                        // Render calls run after a frame is drawn and before it is swapped: the
                        // finished frame.
                        RenderSystem.recordRenderCall(
                                () -> {
                                    try {
                                        final RenderTarget target =
                                                Minecraft.getInstance().getMainRenderTarget();
                                        final NativeImage image =
                                                Screenshot.takeScreenshot(
                                                        target.width, target.height, target);
                                        try {
                                            final File file = new File(path);
                                            final File parent =
                                                    file.getAbsoluteFile().getParentFile();
                                            if (!parent.isDirectory() && !parent.mkdirs()) {
                                                throw new IllegalStateException(
                                                        "cannot create " + parent);
                                            }
                                            image.writeToFile(file);
                                        } finally {
                                            image.close();
                                        }
                                        done.complete("");
                                    } catch (Throwable throwable) {
                                        done.completeExceptionally(throwable);
                                    }
                                });
                        return done;
                    }

                    @Override
                    public CompletableFuture<?> guiScale(final int scale) {
                        return onClient(
                                () -> {
                                    final Minecraft minecraft = Minecraft.getInstance();
                                    minecraft.options.guiScale = scale;
                                    minecraft.resizeDisplay();
                                    return "";
                                });
                    }

                    @Override
                    public CompletableFuture<?> language(final String code) {
                        return onClient(
                                () -> {
                                    final Minecraft minecraft = Minecraft.getInstance();
                                    minecraft.options.languageCode = code;
                                    // The dev instance's vanilla pack.mcmeta has no language
                                    // section, so the manager lists only
                                    // en_us and a resource reload would fall back to it. Load the
                                    // language the way the manager
                                    // does, inject it, and rebuild the screen so its buttons
                                    // measure the new labels.
                                    net.minecraft.client.resources.language.LanguageInfo info =
                                            minecraft.getLanguageManager().getLanguage(code);
                                    if (info == null) {
                                        info =
                                                new net.minecraft.client.resources.language
                                                        .LanguageInfo(code, code, code, false);
                                    }
                                    minecraft.getLanguageManager().setSelected(info);
                                    net.minecraft.locale.Language.inject(
                                            net.minecraft.client.resources.language.ClientLanguage
                                                    .loadFrom(
                                                            minecraft.getResourceManager(),
                                                            java.util.Collections.singletonList(
                                                                    info)));
                                    final Class<?> optionsScreen =
                                            Class.forName(
                                                    FULL_PACKAGE + "screen.DebugOptionsScreen");
                                    if (optionsScreen.isInstance(minecraft.screen)) {
                                        minecraft.setScreen(
                                                (Screen)
                                                        optionsScreen
                                                                .getConstructor()
                                                                .newInstance());
                                    }
                                    return "";
                                });
                    }

                    @Override
                    public CompletableFuture<?> geometry(final String path) {
                        return onClient(
                                () -> {
                                    final Minecraft minecraft = Minecraft.getInstance();
                                    final Screen screen = minecraft.screen;
                                    if (screen == null) {
                                        throw new IllegalStateException("no screen is open");
                                    }
                                    final StringBuilder json = new StringBuilder();
                                    json.append("{\n  \"guiWidth\": ")
                                            .append(screen.width)
                                            .append(",\n  \"guiHeight\": ")
                                            .append(screen.height)
                                            .append(",\n  \"guiScale\": ")
                                            .append(minecraft.getWindow().getGuiScale())
                                            .append(",\n  \"windowWidth\": ")
                                            .append(minecraft.getWindow().getWidth())
                                            .append(",\n  \"windowHeight\": ")
                                            .append(minecraft.getWindow().getHeight())
                                            .append(",\n  \"widgets\": [");
                                    boolean first = true;
                                    for (GuiEventListener listener : screen.children()) {
                                        if (!(listener instanceof AbstractWidget)) {
                                            continue;
                                        }
                                        final AbstractWidget widget = (AbstractWidget) listener;
                                        json.append(first ? "\n" : ",\n");
                                        first = false;
                                        json.append("    {\"type\": \"")
                                                .append(widget.getClass().getSimpleName())
                                                .append("\", \"x\": ")
                                                .append(widget.x)
                                                .append(", \"y\": ")
                                                .append(widget.y)
                                                .append(", \"width\": ")
                                                .append(widget.getWidth())
                                                .append(", \"height\": ")
                                                .append(widget.getHeight())
                                                .append(", \"message\": \"")
                                                .append(escape(widget.getMessage().getString()))
                                                .append("\"}");
                                    }
                                    json.append("\n  ]\n}\n");
                                    final File file = new File(path);
                                    final File parent = file.getAbsoluteFile().getParentFile();
                                    if (!parent.isDirectory() && !parent.mkdirs()) {
                                        throw new IllegalStateException("cannot create " + parent);
                                    }
                                    Files.write(
                                            file.toPath(),
                                            json.toString().getBytes(StandardCharsets.UTF_8));
                                    return "";
                                });
                    }
                });
    }

    private static String escape(final String text) {
        final StringBuilder out = new StringBuilder(text.length() + 8);
        for (int i = 0; i < text.length(); i++) {
            final char c = text.charAt(i);
            switch (c) {
                case '"':
                    out.append("\\\"");
                    break;
                case '\\':
                    out.append("\\\\");
                    break;
                case '\n':
                    out.append("\\n");
                    break;
                case '\r':
                    out.append("\\r");
                    break;
                case '\t':
                    out.append("\\t");
                    break;
                default:
                    if (c < FIRST_PRINTABLE_CHAR) {
                        out.append(String.format("\\u%04x", (int) c));
                    } else {
                        out.append(c);
                    }
            }
        }
        return out.toString();
    }

    private static <T> CompletableFuture<T> onClient(final Callable<T> task) {
        final CompletableFuture<T> future = new CompletableFuture<>();
        Minecraft.getInstance()
                .execute(
                        () -> {
                            try {
                                future.complete(task.call());
                            } catch (Throwable throwable) {
                                future.completeExceptionally(
                                        throwable instanceof InvocationTargetException
                                                        && throwable.getCause() != null
                                                ? throwable.getCause()
                                                : throwable);
                            }
                        });
        return future;
    }

    // The full edition's debug entry list is reached by reflection: the testworld mod also runs in
    // instances that do not have it (speedrun, vanilla), where these requests fail.
    private static Object entryList() throws Exception {
        final Class<?> client;
        try {
            client = Class.forName(FULL_PACKAGE + "DebugHudBackportClient");
        } catch (ClassNotFoundException e) {
            throw new IllegalStateException("the full edition is not installed in this instance");
        }
        final Object list = client.getMethod("entries").invoke(null);
        if (list == null) {
            throw new IllegalStateException(
                    "the full edition's debug entry list is not initialized");
        }
        return list;
    }

    @SuppressWarnings("unchecked")
    private static java.util.Set<ResourceLocation> entryIds() throws Exception {
        entryList();
        final Class<?> entries = Class.forName(FULL_PACKAGE + "debug.DebugScreenEntries");
        return ((Map<ResourceLocation, ?>) entries.getMethod("allEntries").invoke(null)).keySet();
    }

    private static void setStatus(final ResourceLocation id, final String status) throws Exception {
        final Object list = entryList();
        final Class<?> statusClass =
                Class.forName(FULL_PACKAGE + "debug.EnumDebugScreenEntryStatus");
        final Object value =
                statusClass.getMethod("bySerializedName", String.class).invoke(null, status);
        if (value == null) {
            throw new IllegalArgumentException(
                    "unknown status " + status + "; use alwaysOn, inOverlay or never");
        }
        final Method method =
                list.getClass().getMethod("setStatus", ResourceLocation.class, statusClass);
        method.invoke(list, id, value);
    }

    private static IntegratedServer server() {
        final IntegratedServer server = Minecraft.getInstance().getSingleplayerServer();
        if (server == null) {
            throw new IllegalStateException("not in a singleplayer world");
        }
        return server;
    }

    private static ServerPlayer player(final IntegratedServer server) {
        final List<ServerPlayer> players = server.getPlayerList().getPlayers();
        if (players.isEmpty()) {
            throw new IllegalStateException("no player in the world");
        }
        return players.get(0);
    }
}
