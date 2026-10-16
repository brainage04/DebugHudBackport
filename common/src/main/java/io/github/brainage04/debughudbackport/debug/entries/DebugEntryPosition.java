package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import java.util.Locale;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryPosition implements DebugScreenEntry {
    private final InfoParity parity;

    /** {@link InfoParity#VANILLA} leaves out the region file, which 1.16.1's F3 does not show. */
    public DebugEntryPosition(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity entity = minecraft.getCameraEntity();
        if (entity == null || minecraft.level == null) {
            return;
        }
        BlockPos feetPos = entity.blockPosition();
        ChunkPos chunkPos = new ChunkPos(feetPos);
        Direction direction = entity.getDirection();
        String faceString;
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
        int forcedChunks = serverOrClientLevel instanceof ServerLevel
                ? ((ServerLevel) serverOrClientLevel).getForcedChunks().size()
                : 0;

        if (displayer.vanillaShows(Line.XYZ)) {
            displayer.addFactToGroup(DebugGroups.POSITION, "XYZ", fact -> fact.formattedValue("%.3f", entity.getX())
                    .text(" / ")
                    .formattedValue("%.5f", entity.getY())
                    .text(" / ")
                    .formattedValue("%.3f", entity.getZ()));
        }
        if (displayer.vanillaShows(Line.BLOCK)) {
            displayer.addFactToGroup(DebugGroups.POSITION, "Block", fact -> fact.value(feetPos.getX())
                    .text(" ")
                    .value(feetPos.getY())
                    .text(" ")
                    .value(feetPos.getZ()));
        }
        if (displayer.vanillaShows(Line.CHUNK)) {
            displayer.addFactToGroup(DebugGroups.POSITION, "Chunk", fact -> {
                fact.value(chunkPos.x)
                        .text(" ")
                        .value(feetPos.getY() >> 4)
                        .text(" ")
                        .value(chunkPos.z);
                if (parity == InfoParity.MODERN) {
                    fact.text(" [")
                            .value(chunkPos.getRegionLocalX())
                            .text(" ")
                            .value(chunkPos.getRegionLocalZ())
                            .text(" in ")
                            .formattedValue("r.%d.%d.mca", chunkPos.getRegionX(), chunkPos.getRegionZ())
                            .text("]");
                }
            });
        }
        if (displayer.vanillaShows(Line.FACING)) {
            displayer.addFactToGroup(DebugGroups.POSITION, "Facing", fact -> fact.value(direction.toString())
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
        if (displayer.vanillaShows(Line.FORCED_CHUNKS)) {
            String dimension = minecraft.level.dimension().location().toString();
            displayer.addFactToGroup(DebugGroups.POSITION, "Dimension", fact -> fact.value(dimension));
            if (forcedChunks > 0 || parity == InfoParity.VANILLA) {
                displayer.addFactToGroup(DebugGroups.POSITION, "Forced Chunks", fact -> fact.value(forcedChunks));
            }
        }
    }

    /**
     * The feet position inside its 16x16x16 section; allowed with reduced debug info. Vanilla
     * prints it on its {@code Chunk-relative:} line with reduced debug info, and as the first three
     * numbers of its {@code Chunk:} line otherwise.
     */
    public static final class Section implements DebugScreenEntry {
        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            Minecraft minecraft = Minecraft.getInstance();
            Entity entity = minecraft.getCameraEntity();
            if (entity == null || !displayer.vanillaShows(minecraft.showOnlyReducedInfo() ? Line.CHUNK_RELATIVE : Line.CHUNK)) {
                return;
            }
            BlockPos feetPos = entity.blockPosition();
            String relative = String.format(Locale.ROOT, "%02d %02d %02d", feetPos.getX() & 15, feetPos.getY() & 15, feetPos.getZ() & 15);
            displayer.addFactToGroup(DebugGroups.POSITION, "Section-Relative", fact -> fact.value(relative));
        }

        @Override
        public boolean isAllowed(boolean reducedDebugInfo) {
            return true;
        }
    }
}
