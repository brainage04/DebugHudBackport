package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryPosition implements IDebugScreenEntry {

    private static final int SECTION_SHIFT = 4;
    private final EnumInfoParity parity;

    public DebugEntryPosition(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Entity entity = minecraft.getCameraEntity();
        if (entity == null || minecraft.level == null) {
            return;
        }
        final BlockPos feetPos = entity.blockPosition();
        final ChunkPos chunkPos = new ChunkPos(feetPos);
        final Direction direction = entity.getDirection();
        final String faceString;
        switch (direction) {
            case NORTH:
                faceString = "Towards negative Z";
                break;
            case SOUTH:
                faceString = "Towards positive Z";
                break;
            case WEST:
                faceString = "Towards negative X";
                break;
            case EAST:
                faceString = "Towards positive X";
                break;
            default:
                faceString = "Invalid";
        }
        final int forcedChunks =
                serverOrClientLevel instanceof ServerLevel
                        ? ((ServerLevel) serverOrClientLevel).getForcedChunks().size()
                        : 0;

        if (displayer.vanillaShows(EnumLine.XYZ)) {
            displayer.addFactToGroup(
                    DebugGroups.POSITION,
                    "XYZ",
                    fact ->
                            fact.formattedValue("%.3f", entity.getX())
                                    .text(" / ")
                                    .formattedValue("%.5f", entity.getY())
                                    .text(" / ")
                                    .formattedValue("%.3f", entity.getZ()));
        }
        if (displayer.vanillaShows(EnumLine.BLOCK)) {
            displayer.addFactToGroup(
                    DebugGroups.POSITION,
                    "Block",
                    fact ->
                            fact.value(feetPos.getX())
                                    .text(" ")
                                    .value(feetPos.getY())
                                    .text(" ")
                                    .value(feetPos.getZ()));
        }
        if (displayer.vanillaShows(EnumLine.CHUNK)) {
            displayer.addFactToGroup(
                    DebugGroups.POSITION,
                    "Chunk",
                    fact -> {
                        fact.value(chunkPos.x)
                                .text(" ")
                                .value(feetPos.getY() >> SECTION_SHIFT)
                                .text(" ")
                                .value(chunkPos.z);
                        if (this.parity == EnumInfoParity.MODERN) {
                            fact.text(" [")
                                    .value(chunkPos.getRegionLocalX())
                                    .text(" ")
                                    .value(chunkPos.getRegionLocalZ())
                                    .text(" in ")
                                    .formattedValue(
                                            "r.%d.%d.mca",
                                            chunkPos.getRegionX(), chunkPos.getRegionZ())
                                    .text("]");
                        }
                    });
        }
        if (displayer.vanillaShows(EnumLine.FACING)) {
            displayer.addFactToGroup(
                    DebugGroups.POSITION,
                    "Facing",
                    fact ->
                            fact.value(direction.toString())
                                    .text(" (")
                                    .value(faceString)
                                    .text(") (")
                                    .formattedValue("%.1f", Mth.wrapDegrees(entity.yRot))
                                    .text(" / ")
                                    .formattedValue("%.1f", Mth.wrapDegrees(entity.xRot))
                                    .text(")"));
        }
        // Vanilla prints "<dimension> FC: <n>" always, 0 in multiplayer; 26.4 lists the dimension
        // and only lists forced chunks when there are any.
        if (displayer.vanillaShows(EnumLine.FORCED_CHUNKS)) {
            final String dimension = minecraft.level.dimension().location().toString();
            displayer.addFactToGroup(
                    DebugGroups.POSITION, "Dimension", fact -> fact.value(dimension));
            if (forcedChunks > 0 || this.parity == EnumInfoParity.VANILLA) {
                displayer.addFactToGroup(
                        DebugGroups.POSITION, "Forced Chunks", fact -> fact.value(forcedChunks));
            }
        }
    }

    /**
     * The feet position inside its 16x16x16 section; allowed with reduced debug info. Vanilla
     * prints it on its {@code Chunk-relative:} line with reduced debug info, and as the first three
     * numbers of its {@code Chunk:} line otherwise.
     */
    public static final class Section implements IDebugScreenEntry {
        @Override
        public void display(
                final IDebugScreenDisplayer displayer,
                @Nullable final Level serverOrClientLevel,
                @Nullable final LevelChunk clientChunk,
                @Nullable final LevelChunk serverChunk) {
            final Minecraft minecraft = Minecraft.getInstance();
            final Entity entity = minecraft.getCameraEntity();
            if (entity == null
                    || !displayer.vanillaShows(
                            minecraft.showOnlyReducedInfo()
                                    ? EnumLine.CHUNK_RELATIVE
                                    : EnumLine.CHUNK)) {
                return;
            }
            final BlockPos feetPos = entity.blockPosition();
            final String relative =
                    String.format(
                            Locale.ROOT,
                            "%02d %02d %02d",
                            feetPos.getX() & 15,
                            feetPos.getY() & 15,
                            feetPos.getZ() & 15);
            displayer.addFactToGroup(
                    DebugGroups.POSITION, "Section-Relative", fact -> fact.value(relative));
        }

        @Override
        public boolean isAllowed(final boolean reducedDebugInfo) {
            return true;
        }
    }
}
