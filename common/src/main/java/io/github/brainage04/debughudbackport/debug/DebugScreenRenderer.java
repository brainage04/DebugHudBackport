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
import org.jetbrains.annotations.Nullable;

public final class DebugScreenRenderer {
    private final Minecraft minecraft;
    private final IDebugEntrySelection entries;
    private final Supplier<List<String>> helpLines;
    private final EnumInfoParity chunkCaching;
    private static final int COLUMN_GAP = 4;
    private final DebugColumn leftColumn = new DebugColumn(DebugColumn.EnumSide.LEFT);
    private final DebugColumn rightColumn = new DebugColumn(DebugColumn.EnumSide.RIGHT);
    private long lastEntriesVersion = -1L;
    @Nullable private ClientLevel lastLevel;
    @Nullable private ChunkPos lastPos;
    @Nullable private CompletableFuture<LevelChunk> serverChunk;
    private boolean vanillaLayout;
    private int vanillaLayoutWidth = -1;
    private int vanillaLayoutHeight = -1;
    private int vanillaLayoutWindowWidth = -1;
    private int vanillaLayoutWindowHeight = -1;
    private double vanillaLayoutGuiScale = -1.0;

    public DebugScreenRenderer(
            final Minecraft minecraft,
            final IDebugEntrySelection entries,
            final Supplier<List<String>> helpLines,
            final EnumInfoParity chunkCaching) {
        this.minecraft = minecraft;
        this.entries = entries;
        this.helpLines = helpLines;
        this.chunkCaching = chunkCaching;
    }

    public boolean render(final PoseStack poseStack, @Nullable final IVanillaOverlay vanillaCache) {
        final List<ResourceLocation> visibleEntries = this.entries.getCurrentlyEnabled();
        if (visibleEntries.isEmpty()) {
            this.clearColumnCache();
            return true;
        }
        if (this.lastEntriesVersion != this.entries.getCurrentlyEnabledVersion()) {
            this.lastEntriesVersion = this.entries.getCurrentlyEnabledVersion();
            this.clearColumnCache();
        }

        this.minecraft.getProfiler().push("debug");
        this.updateChunkCache(vanillaCache);

        VanillaLines.Result vanillaLines = null;
        if (this.chunkCaching == EnumInfoParity.VANILLA) {
            vanillaLines = vanillaCache.debughudbackport$vanillaLines(poseStack);
            if (vanillaLines == null) {
                this.minecraft.getProfiler().pop();
                return false;
            }
        }
        final VanillaLines.Result lists = vanillaLines;

        final DebugGroupContents leftPriority = new DebugGroupContents(DebugGroups.PRIORITY);
        final DebugGroupContents rightPriority = new DebugGroupContents(DebugGroups.PRIORITY);
        final Map<DebugGroup, DebugGroupContents> groups = new LinkedHashMap<>();
        final IDebugScreenDisplayer displayer =
                new IDebugScreenDisplayer() {
                    @Override
                    public void addPriorityLine(final String line) {
                        if (leftPriority.lines().size() > rightPriority.lines().size()) {
                            rightPriority.lines().add(line);
                        } else {
                            leftPriority.lines().add(line);
                        }
                    }

                    @Override
                    public void addToGroup(final DebugGroup group, final Collection<String> lines) {
                        contents(groups, group).lines().addAll(lines);
                    }

                    @Override
                    public void addToGroup(final DebugGroup group, final String line) {
                        contents(groups, group).lines().add(line);
                    }

                    @Override
                    public void addFactToGroup(
                            final DebugGroup group,
                            final String name,
                            final Consumer<DebugFact> builder) {
                        final DebugFact fact = new DebugFact();
                        builder.accept(fact);
                        contents(groups, group).addFact(name, fact.result());
                    }

                    @Override
                    public boolean vanillaShows(final VanillaLines.EnumLine line) {
                        return lists == null || lists.shows(line);
                    }
                };

        final Level level = this.getLevel();
        LevelChunk client;
        LevelChunk server;
        if (this.chunkCaching == EnumInfoParity.VANILLA) {
            client = null;
            server = null;
            final Entity camera = this.minecraft.getCameraEntity();
            if (!this.minecraft.showOnlyReducedInfo()
                    && camera != null
                    && this.minecraft.level != null
                    && this.minecraft.level.hasChunkAt(camera.blockPosition())) {
                client = vanillaCache.debughudbackport$clientChunk();
                if (client != null && !client.isEmpty()) {
                    server = vanillaCache.debughudbackport$serverChunk();
                }
            }
        } else {
            client = this.getClientChunk();
            server = this.getServerChunk();
        }
        for (ResourceLocation id : visibleEntries) {
            final IDebugScreenEntry entry = this.entries.getEntry(id);
            if (entry != null) {
                entry.display(displayer, level, client, server);
            }
        }

        if (vanillaLines != null && !vanillaLines.unaccounted().isEmpty()) {
            displayer.addToGroup(DebugGroups.MODS, vanillaLines.unaccounted());
        }

        final DebugGroupContents misc = groups.remove(DebugGroups.MISC);
        if (misc != null) {
            groups.put(DebugGroups.MISC, misc);
        }

        final List<String> help = this.helpLines.get();
        if (!help.isEmpty()) {
            displayer.addToGroup(DebugGroups.HELP, help);
        }

        groups.values().removeIf(DebugGroupContents::isEmpty);
        if (this.chunkCaching == EnumInfoParity.VANILLA
                && this.useVanillaLayout(leftPriority, rightPriority, groups)) {
            this.minecraft.getProfiler().pop();
            return false;
        }
        this.leftColumn.newFrame();
        this.rightColumn.newFrame();
        DebugOverlayScale.push();
        this.layout(
                this.leftColumn,
                this.rightColumn,
                leftPriority,
                rightPriority,
                groups,
                poseStack,
                DebugOverlayScale.width(),
                DebugOverlayScale.height());
        DebugOverlayScale.pop();

        this.minecraft.getProfiler().pop();
        return true;
    }

    private boolean useVanillaLayout(
            final DebugGroupContents leftPriority,
            final DebugGroupContents rightPriority,
            final Map<DebugGroup, DebugGroupContents> groups) {
        final Window window = this.minecraft.getWindow();
        final int width = window.getGuiScaledWidth();
        final int height = window.getGuiScaledHeight();
        final int windowWidth = window.getWidth();
        final int windowHeight = window.getHeight();
        final double guiScale = window.getGuiScale();
        if (width != this.vanillaLayoutWidth
                || height != this.vanillaLayoutHeight
                || windowWidth != this.vanillaLayoutWindowWidth
                || windowHeight != this.vanillaLayoutWindowHeight
                || Double.compare(guiScale, this.vanillaLayoutGuiScale) != 0) {
            this.vanillaLayout = false;
            this.vanillaLayoutWidth = width;
            this.vanillaLayoutHeight = height;
            this.vanillaLayoutWindowWidth = windowWidth;
            this.vanillaLayoutWindowHeight = windowHeight;
            this.vanillaLayoutGuiScale = guiScale;
        }
        if (!this.vanillaLayout) {
            final DebugColumn left = DebugColumn.measuring(this.leftColumn);
            final DebugColumn right = DebugColumn.measuring(this.rightColumn);
            final boolean placedAll =
                    this.layout(
                            left, right, leftPriority, rightPriority, groups, null, width, height);
            this.vanillaLayout =
                    !placedAll
                            || left.getBottom() > height
                            || right.getBottom() > height
                            || columnsCollide(left.getWidest(), right.getWidest(), width)
                            || this.coversVanillaCharts(left, width, height)
                            || this.coversVanillaCharts(right, width, height);
        }
        return this.vanillaLayout;
    }

    private boolean coversVanillaCharts(
            final DebugColumn column, final int width, final int height) {
        if (this.minecraft.options.renderDebugCharts) {
            final Window window = this.minecraft.getWindow();
            final double scale = window.getGuiScale();
            final int x0 = (int) Math.floor((window.getWidth() - 346) / scale);
            final int y0 = (int) Math.floor((window.getHeight() - 432) / scale);
            if (column.overlaps(x0, y0, width, height)) {
                return true;
            }
        }
        if (this.minecraft.options.renderFpsChart) {
            final int chartWidth = Math.min(width / 2, 240);
            final int fpsTop =
                    height
                            - Math.max(
                                    69,
                                    tallestBar(this.minecraft.getFrameTimer(), chartWidth, 30, 60)
                                            - 1);
            if (column.overlaps(0, fpsTop, chartWidth, height)) {
                return true;
            }
            final IntegratedServer server = this.minecraft.getSingleplayerServer();
            if (server != null) {
                final int tpsTop =
                        height
                                - Math.max(
                                        69,
                                        tallestBar(server.getFrameTimer(), chartWidth, 60, 20) - 1);
                if (column.overlaps(width - chartWidth, tpsTop, width, height)) {
                    return true;
                }
            }
        }
        return false;
    }

    static boolean columnsCollide(
            final int leftWidest, final int rightWidest, final int screenWidth) {
        final int leftOuterRight = DebugGroupContents.MARGIN + leftWidest + 1;
        final int rightOuterLeft = screenWidth - DebugGroupContents.MARGIN - rightWidest - 1;
        if (leftWidest > 0 && rightWidest > 0 && leftOuterRight + COLUMN_GAP > rightOuterLeft) {
            return true;
        }
        return (leftWidest > 0 && leftOuterRight > screenWidth)
                || (rightWidest > 0 && rightOuterLeft < 0);
    }

    private static int tallestBar(
            final FrameTimer frameTimer,
            final int samples,
            final int scale,
            final int ticksPerSecond) {
        final long[] log = frameTimer.getLog();
        final int skipped = Math.max(0, log.length - samples);
        int tallest = 0;
        for (int index = frameTimer.wrapIndex(frameTimer.getLogStart() + skipped);
                index != frameTimer.getLogEnd();
                index = frameTimer.wrapIndex(index + 1)) {
            tallest =
                    Math.max(tallest, frameTimer.scaleSampleTo(log[index], scale, ticksPerSecond));
        }
        return tallest;
    }

    private boolean layout(
            final DebugColumn left,
            final DebugColumn right,
            final DebugGroupContents leftPriority,
            final DebugGroupContents rightPriority,
            final Map<DebugGroup, DebugGroupContents> allGroups,
            @Nullable final PoseStack poseStack,
            final int screenWidth,
            final int screenHeight) {
        final Map<DebugGroup, DebugGroupContents> groups = new LinkedHashMap<>(allGroups);
        if (!leftPriority.lines().isEmpty()) {
            left.add(leftPriority, poseStack, this.minecraft.font, screenWidth);
        }
        if (!rightPriority.lines().isEmpty()) {
            right.add(rightPriority, poseStack, this.minecraft.font, screenWidth);
        }

        this.placePrevious(left, groups, poseStack, screenWidth, screenHeight);
        this.placePrevious(right, groups, poseStack, screenWidth, screenHeight);

        final Iterator<DebugGroupContents> iterator = groups.values().iterator();
        while (iterator.hasNext()) {
            final DebugGroupContents contents = iterator.next();
            final DebugColumn.EnumSide preferred = contents.group().preferredColumn();
            if (preferred == DebugColumn.EnumSide.LEFT && !left.isFull(screenHeight)) {
                left.add(contents, poseStack, this.minecraft.font, screenWidth);
                iterator.remove();
            } else if (preferred == DebugColumn.EnumSide.RIGHT && !right.isFull(screenHeight)) {
                right.add(contents, poseStack, this.minecraft.font, screenWidth);
                iterator.remove();
            }
        }

        boolean placedAll = true;
        for (DebugGroupContents contents : groups.values()) {
            if (left.getHeightSoFar() < right.getHeightSoFar() && !left.isFull(screenHeight)) {
                left.add(contents, poseStack, this.minecraft.font, screenWidth);
            } else if (!right.isFull(screenHeight)) {
                right.add(contents, poseStack, this.minecraft.font, screenWidth);
            } else {
                placedAll = false;
            }
        }
        return placedAll;
    }

    private void placePrevious(
            final DebugColumn column,
            final Map<DebugGroup, DebugGroupContents> groups,
            @Nullable final PoseStack poseStack,
            final int screenWidth,
            final int screenHeight) {
        for (DebugGroup group : column.getPreviousGroups()) {
            if (column.isFull(screenHeight)) {
                return;
            }
            final DebugGroupContents contents = groups.remove(group);
            if (contents != null) {
                column.add(contents, poseStack, this.minecraft.font, screenWidth);
            }
        }
    }

    private static DebugGroupContents contents(
            final Map<DebugGroup, DebugGroupContents> groups, final DebugGroup group) {
        DebugGroupContents contents = groups.get(group);
        if (contents == null) {
            contents = new DebugGroupContents(group);
            groups.put(group, contents);
        }
        return contents;
    }

    public void clearColumnCache() {
        this.leftColumn.clear();
        this.rightColumn.clear();
    }

    public void debugScreenClosed() {
        this.vanillaLayout = false;
    }

    private void updateChunkCache(@Nullable final IVanillaOverlay vanillaCache) {
        final Entity camera = this.minecraft.getCameraEntity();
        final ChunkPos chunkPos = camera == null ? null : new ChunkPos(camera.blockPosition());
        if (this.chunkCaching == EnumInfoParity.VANILLA) {
            if (!this.minecraft.showOnlyReducedInfo()) {
                vanillaCache.debughudbackport$moveTo(chunkPos);
            }
            return;
        }
        if (this.minecraft.level != this.lastLevel || !Objects.equals(this.lastPos, chunkPos)) {
            this.lastLevel = this.minecraft.level;
            this.lastPos = chunkPos;
            this.serverChunk = null;
        }
    }

    @Nullable
    private ServerLevel getServerLevel() {
        final IntegratedServer server = this.minecraft.getSingleplayerServer();
        return server == null || this.minecraft.level == null
                ? null
                : server.getLevel(this.minecraft.level.dimension());
    }

    @Nullable
    private Level getLevel() {
        final ServerLevel serverLevel = this.getServerLevel();
        return serverLevel != null ? serverLevel : this.minecraft.level;
    }

    @Nullable
    private LevelChunk getClientChunk() {
        if (this.minecraft.level == null || this.lastPos == null) {
            return null;
        }
        return this.minecraft.level.getChunk(this.lastPos.x, this.lastPos.z);
    }

    @Nullable
    private LevelChunk getServerChunk() {
        if (this.minecraft.level == null || this.lastPos == null) {
            return null;
        }
        if (this.serverChunk == null) {
            final ServerLevel serverLevel = this.getServerLevel();
            if (serverLevel == null) {
                return null;
            }
            this.serverChunk =
                    serverLevel
                            .getChunkSource()
                            .getChunkFuture(this.lastPos.x, this.lastPos.z, ChunkStatus.FULL, false)
                            .thenApply(
                                    result ->
                                            result.map(
                                                    chunk -> (LevelChunk) chunk, failure -> null))
                            .exceptionally(ignored -> null);
        }
        final LevelChunk chunk = this.serverChunk.getNow(null);
        if (chunk == null && this.serverChunk.isDone()) {
            this.serverChunk = null;
        }
        return chunk;
    }
}
