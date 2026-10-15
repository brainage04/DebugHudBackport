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
    /** Space kept between the two columns when fitting the {@link InfoParity#VANILLA} layout. */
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
    @Nullable
    private LevelChunk vanillaClientChunk;

    /**
     * @param helpLines the edition's Help group lines for this frame; empty to leave the group out
     * @param chunkCaching how the client and server chunks handed to entries are looked up.
     *     {@link InfoParity#MODERN} looks the client chunk up every frame and retries the server
     *     chunk until it loads. {@link InfoParity#VANILLA} copies vanilla 1.16.1's cache: both are
     *     fetched once per chunk position (a dimension change at the same chunk keeps them), only
     *     while full debug info is shown, the server chunk falls back to the client chunk without
     *     an integrated server, and {@link #clearChunkCache} empties it when vanilla does.
     *     {@link InfoParity#VANILLA} also shrinks the layout when it would not fit on screen
     *     ({@link #vanillaFittingScale}).
     */
    public DebugScreenRenderer(
            Minecraft minecraft, DebugEntrySelection entries, Supplier<List<String>> helpLines, InfoParity chunkCaching) {
        this.minecraft = minecraft;
        this.entries = entries;
        this.helpLines = helpLines;
        this.chunkCaching = chunkCaching;
    }

    public void render(PoseStack poseStack) {
        List<ResourceLocation> visibleEntries = entries.getCurrentlyEnabled();
        if (visibleEntries.isEmpty() || minecraft.level == null) {
            clearColumnCache();
            return;
        }
        if (lastEntriesVersion != entries.getCurrentlyEnabledVersion()) {
            lastEntriesVersion = entries.getCurrentlyEnabledVersion();
            clearColumnCache();
        }

        minecraft.getProfiler().push("debug");
        updateChunkCache();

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
                client = getVanillaClientChunk();
                if (client != null && !client.isEmpty()) {
                    server = getVanillaServerChunk();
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
        DebugOverlayScale.push(chunkCaching == InfoParity.VANILLA
                ? vanillaFittingScale(leftPriority, rightPriority, groups)
                : Integer.MAX_VALUE);
        layout(leftColumn, rightColumn, leftPriority, rightPriority, groups, poseStack,
                DebugOverlayScale.width(), DebugOverlayScale.height());
        DebugOverlayScale.pop();

        minecraft.getProfiler().pop();
    }

    /**
     * Vanilla 1.16.1 shows all of its F3 information at any window size its GUI scale allows, and
     * the titled groups take more room than its plain lines. So that nothing vanilla shows is
     * left out, the {@link InfoParity#VANILLA} layout steps the GUI scale down until every group
     * fits on screen without the columns overlapping (or the scale is 1).
     */
    private int vanillaFittingScale(
            DebugGroupContents leftPriority, DebugGroupContents rightPriority, Map<DebugGroup, DebugGroupContents> groups) {
        Window window = minecraft.getWindow();
        int scale = (int) window.getGuiScale();
        for (; scale > 1; scale--) {
            int width = window.getWidth() / scale;
            int height = window.getHeight() / scale;
            DebugColumn left = DebugColumn.measuring(leftColumn);
            DebugColumn right = DebugColumn.measuring(rightColumn);
            boolean placedAll = layout(left, right, leftPriority, rightPriority, groups, null, width, height);
            if (placedAll
                    && left.getBottom() <= height
                    && right.getBottom() <= height
                    && left.getWidest() + right.getWidest() + COLUMN_GAP <= width) {
                break;
            }
        }
        return scale;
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

    /** Empties the {@link InfoParity#VANILLA} chunk cache, as vanilla's {@code Gui.clearCache} does. */
    public void clearChunkCache() {
        vanillaClientChunk = null;
        serverChunk = null;
    }

    private void updateChunkCache() {
        Entity camera = minecraft.getCameraEntity();
        ChunkPos chunkPos = camera == null ? null : new ChunkPos(camera.blockPosition());
        if (chunkCaching == InfoParity.VANILLA) {
            // Vanilla tracks the position only while showing full info, and ignores level changes.
            if (!minecraft.showOnlyReducedInfo() && !Objects.equals(lastPos, chunkPos)) {
                lastPos = chunkPos;
                clearChunkCache();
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

    @Nullable
    private LevelChunk getVanillaClientChunk() {
        if (vanillaClientChunk == null && lastPos != null) {
            vanillaClientChunk = minecraft.level.getChunk(lastPos.x, lastPos.z);
        }
        return vanillaClientChunk;
    }

    /** Never retried: a chunk that is not loaded to FULL stays unknown until the cache is cleared. */
    @Nullable
    private LevelChunk getVanillaServerChunk() {
        if (serverChunk == null && lastPos != null) {
            ServerLevel serverLevel = getServerLevel();
            serverChunk = serverLevel == null
                    ? CompletableFuture.completedFuture(getVanillaClientChunk())
                    : serverLevel.getChunkSource()
                            .getChunkFuture(lastPos.x, lastPos.z, ChunkStatus.FULL, false)
                            .thenApply(result -> result.map(chunk -> (LevelChunk) chunk, failure -> null));
        }
        return serverChunk == null ? null : serverChunk.getNow(null);
    }
}
