package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
import java.util.function.Supplier;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.FrameTimer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.ChunkStatus;
import net.minecraft.world.level.chunk.LevelChunk;

/** Lays out the enabled entries into titled groups in two columns, as 26.4 Snapshot 2 does. */
public final class DebugScreenRenderer {
    private final Minecraft minecraft;
    private final DebugEntrySelection entries;
    private final Supplier<List<String>> helpLines;
    private final InfoParity chunkCaching;
    /** Space kept between the two columns when checking whether the {@link InfoParity#VANILLA} layout fits. */
    private static final int COLUMN_GAP = 4;
    private final DebugColumn leftColumn = new DebugColumn(DebugColumn.Side.LEFT);
    private final DebugColumn rightColumn = new DebugColumn(DebugColumn.Side.RIGHT);
    private long lastEntriesVersion = -1L;
    @Nullable
    private ClientLevel lastLevel;
    @Nullable
    private ChunkPos lastPos;
    @Nullable
    private CompletableFuture<LevelChunk> serverChunk;
    private boolean vanillaLayout;
    private int vanillaLayoutWidth = -1;
    private int vanillaLayoutHeight = -1;

    /**
     * @param helpLines the edition's Help group lines for this frame; empty to leave the group out
     * @param chunkCaching how the client and server chunks handed to entries are looked up.
     *     {@link InfoParity#MODERN} looks the client chunk up every frame and retries the server
     *     chunk until it loads. {@link InfoParity#VANILLA} reads vanilla 1.16.1's own F3 cache
     *     ({@link VanillaOverlay}): both are fetched once per chunk position (a dimension change
     *     at the same chunk keeps them), only while full debug info is shown, the server chunk falls
     *     back to the client chunk without an integrated server, and vanilla empties it itself.
     *     {@link InfoParity#VANILLA} also hands the screen to vanilla's own F3 text when the
     *     groups would not fit ({@link #useVanillaLayout}), and shows the lines other mods add to
     *     vanilla's F3 lists in their own group ({@link VanillaOverlay#debughudbackport$vanillaLines}).
     */
    public DebugScreenRenderer(
            Minecraft minecraft, DebugEntrySelection entries, Supplier<List<String>> helpLines, InfoParity chunkCaching) {
        this.minecraft = minecraft;
        this.entries = entries;
        this.helpLines = helpLines;
        this.chunkCaching = chunkCaching;
    }

    /**
     * Draws the enabled entries; returns false when vanilla's own F3 text should be drawn instead
     * (only for {@link InfoParity#VANILLA}).
     *
     * @param vanillaCache vanilla's F3 chunk cache; required for {@link InfoParity#VANILLA}, which
     *     is only drawn from the debug overlay, and unused otherwise
     */
    public boolean render(PoseStack poseStack, @Nullable VanillaOverlay vanillaCache) {
        List<ResourceLocation> visibleEntries = entries.getCurrentlyEnabled();
        if (visibleEntries.isEmpty()) {
            clearColumnCache();
            return true;
        }
        if (lastEntriesVersion != entries.getCurrentlyEnabledVersion()) {
            lastEntriesVersion = entries.getCurrentlyEnabledVersion();
            clearColumnCache();
        }

        minecraft.getProfiler().push("debug");
        updateChunkCache(vanillaCache);

        // The lines other mods add to vanilla's F3 lists; they go in a group of their own, as they are.
        VanillaLines.Result vanillaLines = null;
        if (chunkCaching == InfoParity.VANILLA) {
            vanillaLines = vanillaCache.debughudbackport$vanillaLines(poseStack);
            if (vanillaLines == null) {
                minecraft.getProfiler().pop();
                return false;
            }
        }
        VanillaLines.Result lists = vanillaLines;

        DebugGroupContents leftPriority = new DebugGroupContents(DebugGroups.PRIORITY);
        DebugGroupContents rightPriority = new DebugGroupContents(DebugGroups.PRIORITY);
        Map<DebugGroup, DebugGroupContents> groups = new LinkedHashMap<>();
        DebugScreenDisplayer displayer = new DebugScreenDisplayer() {
            @Override
            public void addPriorityLine(String line) {
                if (leftPriority.lines().size() > rightPriority.lines().size()) {
                    rightPriority.lines().add(line);
                } else {
                    leftPriority.lines().add(line);
                }
            }

            @Override
            public void addToGroup(DebugGroup group, Collection<String> lines) {
                contents(groups, group).lines().addAll(lines);
            }

            @Override
            public void addToGroup(DebugGroup group, String line) {
                contents(groups, group).lines().add(line);
            }

            @Override
            public void addFactToGroup(DebugGroup group, String name, Consumer<DebugFact> builder) {
                DebugFact fact = new DebugFact();
                builder.accept(fact);
                contents(groups, group).addFact(name, fact.result());
            }

            @Override
            public boolean vanillaShows(VanillaLines.Line... lines) {
                return lists == null || lists.shows(lines);
            }
        };

        Level level = getLevel();
        LevelChunk client;
        LevelChunk server;
        if (chunkCaching == InfoParity.VANILLA) {
            // Vanilla fetches the chunks only when about to show the per-block lines; fetching
            // earlier would cache the empty placeholder of a chunk that has not arrived yet.
            client = null;
            server = null;
            Entity camera = minecraft.getCameraEntity();
            if (!minecraft.showOnlyReducedInfo() && camera != null && minecraft.level.hasChunkAt(camera.blockPosition())) {
                client = vanillaCache.debughudbackport$clientChunk();
                if (client != null && !client.isEmpty()) {
                    server = vanillaCache.debughudbackport$serverChunk();
                }
            }
        } else {
            client = getClientChunk();
            server = getServerChunk();
        }
        for (ResourceLocation id : visibleEntries) {
            DebugScreenEntry entry = entries.getEntry(id);
            if (entry != null) {
                entry.display(displayer, level, client, server);
            }
        }

        if (vanillaLines != null && !vanillaLines.unaccounted().isEmpty()) {
            displayer.addToGroup(DebugGroups.MODS, vanillaLines.unaccounted());
        }

        // The titleless miscellaneous group always goes after the titled ones.
        DebugGroupContents misc = groups.remove(DebugGroups.MISC);
        if (misc != null) {
            groups.put(DebugGroups.MISC, misc);
        }

        List<String> help = helpLines.get();
        if (!help.isEmpty()) {
            displayer.addToGroup(DebugGroups.HELP, help);
        }

        groups.values().removeIf(DebugGroupContents::isEmpty);
        leftColumn.newFrame();
        rightColumn.newFrame();
        if (chunkCaching == InfoParity.VANILLA && useVanillaLayout(leftPriority, rightPriority, groups)) {
            minecraft.getProfiler().pop();
            return false;
        }
        DebugOverlayScale.push();
        layout(leftColumn, rightColumn, leftPriority, rightPriority, groups, poseStack,
                DebugOverlayScale.width(), DebugOverlayScale.height());
        DebugOverlayScale.pop();

        minecraft.getProfiler().pop();
        return true;
    }

    /**
     * Vanilla 1.16.1 shows all of its F3 information at any window size and GUI scale, and the
     * titled groups take more room than its plain lines. When they do not all fit on screen (or
     * the two columns would overlap), the {@link InfoParity#VANILLA} edition leaves the screen to
     * vanilla's own F3 text, which shows exactly vanilla's information and covers exactly as much
     * of the view. Shrinking the groups instead would cover less than vanilla, an advantage.
     *
     * <p>The choice sticks until F3 closes ({@link #debugScreenClosed}) or the screen size changes,
     * so lines that come and go (e.g. looking at the edge of a block) cannot flip it every frame.
     */
    private boolean useVanillaLayout(
            DebugGroupContents leftPriority, DebugGroupContents rightPriority, Map<DebugGroup, DebugGroupContents> groups) {
        Window window = minecraft.getWindow();
        int width = window.getGuiScaledWidth();
        int height = window.getGuiScaledHeight();
        if (width != vanillaLayoutWidth || height != vanillaLayoutHeight) {
            vanillaLayout = false;
            vanillaLayoutWidth = width;
            vanillaLayoutHeight = height;
        }
        if (!vanillaLayout) {
            DebugColumn left = DebugColumn.measuring(leftColumn);
            DebugColumn right = DebugColumn.measuring(rightColumn);
            boolean placedAll = layout(left, right, leftPriority, rightPriority, groups, null, width, height);
            vanillaLayout = !placedAll
                    || left.getBottom() > height
                    || right.getBottom() > height
                    || left.getWidest() + right.getWidest() + COLUMN_GAP > width
                    || coversVanillaCharts(left, width, height)
                    || coversVanillaCharts(right, width, height);
        }
        return vanillaLayout;
    }

    /**
     * Whether a group would sit under vanilla's profiler pie or fps/tps charts, which the speedrun
     * edition leaves as they are. The taller groups could hide facts there that vanilla's shorter
     * text keeps clear, so vanilla's text is used instead.
     */
    private boolean coversVanillaCharts(DebugColumn column, int width, int height) {
        if (minecraft.options.renderDebugCharts) {
            // 1.16.1's pie background, drawn in window pixels: 352 wide, 10 from the right, 432 tall.
            Window window = minecraft.getWindow();
            double scale = window.getGuiScale();
            int x0 = (int) Math.floor((window.getWidth() - 346) / scale);
            int y0 = (int) Math.floor((window.getHeight() - 432) / scale);
            if (column.overlaps(x0, y0, width, height)) {
                return true;
            }
        }
        if (minecraft.options.renderFpsChart) {
            // 1.16.1's charts: fps left, tps right with a server, each at most 240 wide. The panel is
            // 60 high plus its min/avg/max line, but a bar is as tall as its frame time demands, so a
            // slow frame reaches far above the panel.
            int chartWidth = Math.min(width / 2, 240);
            int fpsTop = height - Math.max(69, tallestBar(minecraft.getFrameTimer(), chartWidth, 30, 60) - 1);
            if (column.overlaps(0, fpsTop, chartWidth, height)) {
                return true;
            }
            IntegratedServer server = minecraft.getSingleplayerServer();
            if (server != null) {
                int tpsTop = height - Math.max(69, tallestBar(server.getFrameTimer(), chartWidth, 60, 20) - 1);
                if (column.overlaps(width - chartWidth, tpsTop, width, height)) {
                    return true;
                }
            }
        }
        return false;
    }

    /** The tallest bar {@code DebugScreenOverlay.drawChart} draws for the newest {@code samples} frames. */
    private static int tallestBar(FrameTimer frameTimer, int samples, int scale, int ticksPerSecond) {
        long[] log = frameTimer.getLog();
        int skipped = Math.max(0, log.length - samples);
        int tallest = 0;
        for (int index = frameTimer.wrapIndex(frameTimer.getLogStart() + skipped); index != frameTimer.getLogEnd();
                index = frameTimer.wrapIndex(index + 1)) {
            tallest = Math.max(tallest, frameTimer.scaleSampleTo(log[index], scale, ticksPerSecond));
        }
        return tallest;
    }

    /**
     * Places the groups in the two columns as 26.4 does, drawing them unless {@code poseStack} is
     * null; returns whether every group found room. {@code groups} is left unchanged.
     */
    private boolean layout(
            DebugColumn left,
            DebugColumn right,
            DebugGroupContents leftPriority,
            DebugGroupContents rightPriority,
            Map<DebugGroup, DebugGroupContents> allGroups,
            @Nullable PoseStack poseStack,
            int screenWidth,
            int screenHeight) {
        Map<DebugGroup, DebugGroupContents> groups = new LinkedHashMap<>(allGroups);
        if (!leftPriority.lines().isEmpty()) {
            left.add(leftPriority, poseStack, minecraft.font, screenWidth);
        }
        if (!rightPriority.lines().isEmpty()) {
            right.add(rightPriority, poseStack, minecraft.font, screenWidth);
        }

        // Keep groups in the column they were in last frame.
        placePrevious(left, groups, poseStack, screenWidth, screenHeight);
        placePrevious(right, groups, poseStack, screenWidth, screenHeight);

        Iterator<DebugGroupContents> iterator = groups.values().iterator();
        while (iterator.hasNext()) {
            DebugGroupContents contents = iterator.next();
            DebugColumn.Side preferred = contents.group().preferredColumn();
            if (preferred == DebugColumn.Side.LEFT && !left.isFull(screenHeight)) {
                left.add(contents, poseStack, minecraft.font, screenWidth);
                iterator.remove();
            } else if (preferred == DebugColumn.Side.RIGHT && !right.isFull(screenHeight)) {
                right.add(contents, poseStack, minecraft.font, screenWidth);
                iterator.remove();
            }
        }

        boolean placedAll = true;
        for (DebugGroupContents contents : groups.values()) {
            if (left.getHeightSoFar() < right.getHeightSoFar() && !left.isFull(screenHeight)) {
                left.add(contents, poseStack, minecraft.font, screenWidth);
            } else if (!right.isFull(screenHeight)) {
                right.add(contents, poseStack, minecraft.font, screenWidth);
            } else {
                placedAll = false;
            }
        }
        return placedAll;
    }

    private void placePrevious(
            DebugColumn column,
            Map<DebugGroup, DebugGroupContents> groups,
            @Nullable PoseStack poseStack,
            int screenWidth,
            int screenHeight) {
        for (DebugGroup group : column.getPreviousGroups()) {
            if (column.isFull(screenHeight)) {
                return;
            }
            DebugGroupContents contents = groups.remove(group);
            if (contents != null) {
                column.add(contents, poseStack, minecraft.font, screenWidth);
            }
        }
    }

    private static DebugGroupContents contents(Map<DebugGroup, DebugGroupContents> groups, DebugGroup group) {
        DebugGroupContents contents = groups.get(group);
        if (contents == null) {
            contents = new DebugGroupContents(group);
            groups.put(group, contents);
        }
        return contents;
    }

    public void clearColumnCache() {
        leftColumn.clear();
        rightColumn.clear();
    }

    /**
     * Called when vanilla's {@code Gui.clearCache} runs, every tick while F3 is closed: the next
     * time F3 opens, the {@link InfoParity#VANILLA} layout tries the groups again.
     */
    public void debugScreenClosed() {
        vanillaLayout = false;
    }

    private void updateChunkCache(@Nullable VanillaOverlay vanillaCache) {
        Entity camera = minecraft.getCameraEntity();
        ChunkPos chunkPos = camera == null ? null : new ChunkPos(camera.blockPosition());
        if (chunkCaching == InfoParity.VANILLA) {
            // Vanilla tracks the position only while showing full info, and ignores level changes.
            if (!minecraft.showOnlyReducedInfo()) {
                vanillaCache.debughudbackport$moveTo(chunkPos);
            }
            return;
        }
        if (minecraft.level != lastLevel || !Objects.equals(lastPos, chunkPos)) {
            lastLevel = minecraft.level;
            lastPos = chunkPos;
            serverChunk = null;
        }
    }

    @Nullable
    private ServerLevel getServerLevel() {
        IntegratedServer server = minecraft.getSingleplayerServer();
        return server == null || minecraft.level == null ? null : server.getLevel(minecraft.level.dimension());
    }

    @Nullable
    private Level getLevel() {
        ServerLevel serverLevel = getServerLevel();
        return serverLevel != null ? serverLevel : minecraft.level;
    }

    /**
     * Looked up every frame rather than cached: until its packet arrives the client returns an
     * empty placeholder, and reloading a chunk replaces the object. The lookup is an array read.
     */
    @Nullable
    private LevelChunk getClientChunk() {
        if (minecraft.level == null || lastPos == null) {
            return null;
        }
        return minecraft.level.getChunk(lastPos.x, lastPos.z);
    }

    @Nullable
    private LevelChunk getServerChunk() {
        if (minecraft.level == null || lastPos == null) {
            return null;
        }
        if (serverChunk == null) {
            ServerLevel serverLevel = getServerLevel();
            if (serverLevel == null) {
                return null;
            }
            serverChunk = serverLevel.getChunkSource()
                    .getChunkFuture(lastPos.x, lastPos.z, ChunkStatus.FULL, false)
                    .thenApply(result -> result.map(chunk -> (LevelChunk) chunk, failure -> null));
        }
        LevelChunk chunk = serverChunk.getNow(null);
        if (chunk == null && serverChunk.isDone()) {
            // The chunk was not loaded to FULL yet (e.g. right after a teleport): ask again next frame.
            serverChunk = null;
        }
        return chunk;
    }

}
