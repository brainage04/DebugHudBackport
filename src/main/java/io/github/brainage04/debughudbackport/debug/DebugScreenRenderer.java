package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.Arrays;
import java.util.Collection;
import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;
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
    private final DebugScreenEntryList entries;
    private final DebugColumn leftColumn = new DebugColumn(DebugColumn.Side.LEFT);
    private final DebugColumn rightColumn = new DebugColumn(DebugColumn.Side.RIGHT);
    private long lastEntriesVersion = -1L;
    @Nullable
    private ClientLevel lastLevel;
    @Nullable
    private ChunkPos lastPos;
    @Nullable
    private CompletableFuture<LevelChunk> serverChunk;

    public DebugScreenRenderer(Minecraft minecraft, DebugScreenEntryList entries) {
        this.minecraft = minecraft;
        this.entries = entries;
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
        LevelChunk client = getClientChunk();
        LevelChunk server = getServerChunk();
        for (ResourceLocation id : visibleEntries) {
            DebugScreenEntry entry = DebugScreenEntries.getEntry(id);
            if (entry != null) {
                entry.display(displayer, level, client, server);
            }
        }

        // The titleless miscellaneous group always goes after the titled ones.
        DebugGroupContents misc = groups.remove(DebugGroups.MISC);
        if (misc != null) {
            groups.put(DebugGroups.MISC, misc);
        }

        if (entries.isOverlayVisible()) {
            displayer.addToGroup(DebugGroups.HELP, Arrays.asList(
                    "Debug charts: "
                            + formatChart("1", "Profiler", minecraft.options.renderDebugCharts)
                            + "; "
                            + formatChart("2", minecraft.getSingleplayerServer() != null ? "fps + tps" : "fps", minecraft.options.renderFpsChart),
                    "To edit: press [F3+F6]"));
        }

        int screenWidth = minecraft.getWindow().getGuiScaledWidth();
        int screenHeight = minecraft.getWindow().getGuiScaledHeight();
        leftColumn.newFrame();
        rightColumn.newFrame();
        if (!leftPriority.lines().isEmpty()) {
            leftColumn.add(leftPriority, poseStack, minecraft.font, screenWidth);
        }
        if (!rightPriority.lines().isEmpty()) {
            rightColumn.add(rightPriority, poseStack, minecraft.font, screenWidth);
        }

        groups.values().removeIf(DebugGroupContents::isEmpty);

        // Keep groups in the column they were in last frame.
        placePrevious(leftColumn, groups, poseStack, screenWidth, screenHeight);
        placePrevious(rightColumn, groups, poseStack, screenWidth, screenHeight);

        Iterator<DebugGroupContents> iterator = groups.values().iterator();
        while (iterator.hasNext()) {
            DebugGroupContents contents = iterator.next();
            DebugColumn.Side preferred = contents.group().preferredColumn();
            if (preferred == DebugColumn.Side.LEFT && !leftColumn.isFull(screenHeight)) {
                leftColumn.add(contents, poseStack, minecraft.font, screenWidth);
                iterator.remove();
            } else if (preferred == DebugColumn.Side.RIGHT && !rightColumn.isFull(screenHeight)) {
                rightColumn.add(contents, poseStack, minecraft.font, screenWidth);
                iterator.remove();
            }
        }

        for (DebugGroupContents contents : groups.values()) {
            if (leftColumn.getHeightSoFar() < rightColumn.getHeightSoFar() && !leftColumn.isFull(screenHeight)) {
                leftColumn.add(contents, poseStack, minecraft.font, screenWidth);
            } else if (!rightColumn.isFull(screenHeight)) {
                rightColumn.add(contents, poseStack, minecraft.font, screenWidth);
            }
        }

        minecraft.getProfiler().pop();
    }

    private void placePrevious(
            DebugColumn column,
            Map<DebugGroup, DebugGroupContents> groups,
            PoseStack poseStack,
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

    private static String formatChart(String key, String name, boolean visible) {
        return "[F3+" + key + "] " + name + " " + (visible ? "visible" : "hidden");
    }

    public void clearColumnCache() {
        leftColumn.clear();
        rightColumn.clear();
    }

    private void updateChunkCache() {
        Entity camera = minecraft.getCameraEntity();
        ChunkPos chunkPos = camera == null ? null : new ChunkPos(camera.blockPosition());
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
