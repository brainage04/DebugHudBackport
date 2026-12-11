package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaF3;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.DifficultyInstance;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.LightLayer;
import net.minecraft.world.level.NaturalSpawner;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.lighting.LevelLightEngine;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryWorld {
    private DebugEntryWorld() {}

    public static final class Biome implements IDebugScreenEntry {
        private final EnumInfoParity parity;

        public Biome(final EnumInfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                final IDebugScreenDisplayer displayer,
                @Nullable final Level serverOrClientLevel,
                @Nullable final LevelChunk clientChunk,
                @Nullable final LevelChunk serverChunk) {
            if (!displayer.vanillaShows(EnumLine.BIOME)) {
                return;
            }
            final Minecraft minecraft = Minecraft.getInstance();
            final Entity entity = minecraft.getCameraEntity();
            final ClientLevel level = minecraft.level;
            if (entity == null || level == null) {
                return;
            }
            final BlockPos feetPos = entity.blockPosition();
            if (Level.isOutsideBuildHeight(feetPos)) {
                return;
            }
            if (this.parity == EnumInfoParity.VANILLA
                    && !VanillaF3.showsBlockLines(level, feetPos, clientChunk)) {
                return;
            }
            final ResourceLocation biome = Registry.BIOME.getKey(level.getBiome(feetPos));
            final String name = biome == null ? "[unregistered]" : biome.toString();
            displayer.addFactToGroup(DebugGroups.POSITION, "Biome", fact -> fact.value(name));
        }
    }

    public static final class Light implements IDebugScreenEntry {
        private final EnumInfoParity parity;

        public Light(final EnumInfoParity parity) {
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
            final ClientLevel level = minecraft.level;
            if (entity == null || level == null) {
                return;
            }
            final BlockPos feetPos = entity.blockPosition();
            if (this.parity == EnumInfoParity.VANILLA) {
                if (!level.hasChunkAt(feetPos)) {
                    if (displayer.vanillaShows(EnumLine.OUTSIDE_OF_WORLD)) {
                        displayer.addToGroup(DebugGroups.MISC, "Outside of world...");
                    }
                    return;
                }
                if (clientChunk == null || clientChunk.isEmpty()) {
                    if (displayer.vanillaShows(EnumLine.WAITING_FOR_CHUNK)) {
                        displayer.addToGroup(DebugGroups.MISC, "Waiting for chunk...");
                    }
                    return;
                }
            }
            if (displayer.vanillaShows(EnumLine.CLIENT_LIGHT)) {
                final int raw =
                        level.getChunkSource().getLightEngine().getRawBrightness(feetPos, 0);
                final int sky = level.getBrightness(LightLayer.SKY, feetPos);
                final int block = level.getBrightness(LightLayer.BLOCK, feetPos);
                displayer.addFactToGroup(
                        DebugGroups.MISC,
                        this.parity == EnumInfoParity.MODERN ? "Light" : "Client Light",
                        fact ->
                                fact.value(raw)
                                        .text(" (")
                                        .value(sky)
                                        .text(" sky, ")
                                        .value(block)
                                        .text(" block)"));
            }
            if (this.parity == EnumInfoParity.VANILLA
                    && displayer.vanillaShows(EnumLine.SERVER_LIGHT)) {
                if (serverChunk != null && serverOrClientLevel != null) {
                    final LevelLightEngine lightEngine =
                            serverOrClientLevel.getChunkSource().getLightEngine();
                    final int serverSky =
                            lightEngine.getLayerListener(LightLayer.SKY).getLightValue(feetPos);
                    final int serverBlock =
                            lightEngine.getLayerListener(LightLayer.BLOCK).getLightValue(feetPos);
                    displayer.addFactToGroup(
                            DebugGroups.MISC,
                            "Server Light",
                            fact ->
                                    fact.value(serverSky)
                                            .text(" sky, ")
                                            .value(serverBlock)
                                            .text(" block"));
                } else {
                    displayer.addFactToGroup(
                            DebugGroups.MISC,
                            "Server Light",
                            fact -> fact.value("??").text(" sky, ").value("??").text(" block"));
                }
            }
        }
    }

    /**
     * In multiplayer the renderer's vanilla chunk cache hands over the client chunk as the server
     * chunk; the heightmaps the client is not sent then read -1.
     *
     * <p>Vanilla prints the client heightmaps on one line ({@code CH}) and the server ones on
     * another ({@code SH}); a type on both is one fact here. With only one of the two lines in
     * vanilla's lists that fact shows the one value, named {@code (client)} or {@code (server)}.
     */
    public static final class HeightmapInfo implements IDebugScreenEntry {
        private static final Map<Heightmap.Types, String> NAMES =
                new EnumMap<>(Heightmap.Types.class);

        static {
            NAMES.put(Heightmap.Types.WORLD_SURFACE_WG, "(WG) Surface");
            NAMES.put(Heightmap.Types.WORLD_SURFACE, "Surface");
            NAMES.put(Heightmap.Types.OCEAN_FLOOR_WG, "(WG) Ocean Floor");
            NAMES.put(Heightmap.Types.OCEAN_FLOOR, "Ocean Floor");
            NAMES.put(Heightmap.Types.MOTION_BLOCKING, "Motion");
            NAMES.put(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, "Motion (w/o Leaves)");
        }

        private final EnumInfoParity parity;

        public HeightmapInfo(final EnumInfoParity parity) {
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
            if (entity == null || clientChunk == null || minecraft.level == null) {
                return;
            }
            if (clientChunk.isEmpty()) {
                // Not received yet: 1.16.1's placeholder chunk has no heightmaps.
                return;
            }
            final BlockPos feetPos = entity.blockPosition();
            if (this.parity == EnumInfoParity.VANILLA && !minecraft.level.hasChunkAt(feetPos)) {
                return;
            }
            final boolean clientLine = displayer.vanillaShows(EnumLine.CLIENT_HEIGHTMAPS);
            final boolean serverLine = displayer.vanillaShows(EnumLine.SERVER_HEIGHTMAPS);
            for (Heightmap.Types type : Heightmap.Types.values()) {
                // 1.16.1's full chunk creates the four heightmaps a full chunk has, but the client
                // is sent only the two sendToClient ones (the others read -1), and the
                // worldgen-only
                // (WG) types are never created, so reading one would hit a missing heightmap.
                final boolean onClient = type.sendToClient() && clientLine;
                final boolean onServer =
                        serverChunk != null && type.keepAfterWorldgen() && serverLine;
                // Vanilla's SH line prints ?? for every server heightmap while the server chunk is
                // unknown.
                final boolean serverUnknown =
                        this.parity == EnumInfoParity.VANILLA
                                && type.keepAfterWorldgen()
                                && serverChunk == null
                                && serverLine;
                final boolean oneLine =
                        type.sendToClient() && type.keepAfterWorldgen() && clientLine != serverLine;
                if (!onClient && !onServer) {
                    if (serverUnknown) {
                        displayer.addFactToGroup(
                                DebugGroups.HEIGHTMAP,
                                NAMES.get(type),
                                fact -> {
                                    fact.value("??");
                                    if (oneLine) {
                                        fact.text(" (server)");
                                    }
                                });
                    }
                    continue;
                }
                final int clientHeight =
                        onClient ? clientChunk.getHeight(type, feetPos.getX(), feetPos.getZ()) : 0;
                final int serverHeight =
                        onServer ? serverChunk.getHeight(type, feetPos.getX(), feetPos.getZ()) : 0;
                displayer.addFactToGroup(
                        DebugGroups.HEIGHTMAP,
                        NAMES.get(type),
                        fact -> {
                            if (serverUnknown) {
                                fact.value(clientHeight)
                                        .text(" (client), ")
                                        .value("??")
                                        .text(" (server)");
                            } else if (onClient && onServer && clientHeight != serverHeight) {
                                fact.value(clientHeight)
                                        .text(" (client), ")
                                        .value(serverHeight)
                                        .text(" (server)");
                            } else if (onClient) {
                                fact.value(clientHeight);
                                if (oneLine) {
                                    fact.text(" (client)");
                                }
                            } else {
                                fact.value(serverHeight);
                                if (oneLine) {
                                    fact.text(" (server)");
                                }
                            }
                        });
            }
        }
    }

    /**
     * {@link EnumInfoParity#VANILLA} computes it in multiplayer too, from the client level and
     * chunk, and with no inhabited time or moon brightness until the integrated server's chunk has
     * loaded, as vanilla does.
     */
    public static final class LocalDifficulty implements IDebugScreenEntry {
        private final EnumInfoParity parity;

        public LocalDifficulty(final EnumInfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                final IDebugScreenDisplayer displayer,
                @Nullable final Level serverOrClientLevel,
                @Nullable final LevelChunk clientChunk,
                @Nullable final LevelChunk serverChunk) {
            if (!displayer.vanillaShows(EnumLine.LOCAL_DIFFICULTY)) {
                return;
            }
            final Minecraft minecraft = Minecraft.getInstance();
            final Entity entity = minecraft.getCameraEntity();
            if (entity == null
                    || serverOrClientLevel == null
                    || Level.isOutsideBuildHeight(entity.blockPosition())) {
                return;
            }
            final DifficultyInstance difficulty;
            if (this.parity == EnumInfoParity.VANILLA) {
                if (minecraft.level == null
                        || !VanillaF3.showsBlockLines(
                                minecraft.level, entity.blockPosition(), clientChunk)) {
                    return;
                }
                difficulty =
                        new DifficultyInstance(
                                serverOrClientLevel.getDifficulty(),
                                serverOrClientLevel.getDayTime(),
                                serverChunk == null ? 0L : serverChunk.getInhabitedTime(),
                                serverChunk == null
                                        ? 0.0F
                                        : serverOrClientLevel.getMoonBrightness());
            } else {
                if (serverChunk == null || !(serverOrClientLevel instanceof ServerLevel)) {
                    return;
                }
                final ServerLevel level = (ServerLevel) serverOrClientLevel;
                difficulty =
                        new DifficultyInstance(
                                level.getDifficulty(),
                                level.getDayTime(),
                                serverChunk.getInhabitedTime(),
                                level.getMoonBrightness());
            }
            displayer.addFactToGroup(
                    DebugGroups.MISC,
                    "Local Difficulty",
                    fact ->
                            fact.formattedValue("%.2f", difficulty.getEffectiveDifficulty())
                                    .text(" // ")
                                    .formattedValue("%.2f", difficulty.getSpecialMultiplier()));
        }
    }

    /**
     * {@link EnumInfoParity#VANILLA} shows the client's day only where vanilla's Local Difficulty
     * line (which carries it) appears: in the build height, once the camera's chunk has arrived.
     */
    public static final class DayCount implements IDebugScreenEntry {
        private final EnumInfoParity parity;

        public DayCount(final EnumInfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                final IDebugScreenDisplayer displayer,
                @Nullable final Level serverOrClientLevel,
                @Nullable final LevelChunk clientChunk,
                @Nullable final LevelChunk serverChunk) {
            if (!displayer.vanillaShows(EnumLine.LOCAL_DIFFICULTY)) {
                return;
            }
            if (this.parity == EnumInfoParity.VANILLA) {
                final Minecraft minecraft = Minecraft.getInstance();
                final Entity entity = minecraft.getCameraEntity();
                final ClientLevel level = minecraft.level;
                if (entity == null
                        || level == null
                        || Level.isOutsideBuildHeight(entity.blockPosition())
                        || !VanillaF3.showsBlockLines(level, entity.blockPosition(), clientChunk)) {
                    return;
                }
                final long day = level.getDayTime() / 24000L;
                displayer.addFactToGroup(DebugGroups.MISC, "Day", fact -> fact.value(day));
            } else if (serverOrClientLevel != null) {
                final long day = serverOrClientLevel.getDayTime() / 24000L;
                displayer.addFactToGroup(DebugGroups.MISC, "Day", fact -> fact.value(day));
            }
        }
    }

    /**
     * {@link EnumInfoParity#VANILLA} shows vanilla's {@code SC: N/A} while the server has no spawn
     * state yet.
     */
    public static final class SpawnCounts implements IDebugScreenEntry {
        private static final Map<MobCategory, String> NAMES = new EnumMap<>(MobCategory.class);

        static {
            NAMES.put(MobCategory.MONSTER, "Monsters");
            NAMES.put(MobCategory.CREATURE, "Creatures");
            NAMES.put(MobCategory.AMBIENT, "Ambients");
            NAMES.put(MobCategory.WATER_CREATURE, "Water Creatures");
            NAMES.put(MobCategory.WATER_AMBIENT, "Water Ambients");
            NAMES.put(MobCategory.MISC, "Misc");
        }

        private final EnumInfoParity parity;

        public SpawnCounts(final EnumInfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                final IDebugScreenDisplayer displayer,
                @Nullable final Level serverOrClientLevel,
                @Nullable final LevelChunk clientChunk,
                @Nullable final LevelChunk serverChunk) {
            if (!displayer.vanillaShows(EnumLine.SPAWN_COUNTS)) {
                return;
            }
            if (Minecraft.getInstance().getCameraEntity() == null
                    || !(serverOrClientLevel instanceof ServerLevel)) {
                return;
            }
            final NaturalSpawner.SpawnState spawnState =
                    ((ServerLevel) serverOrClientLevel).getChunkSource().getLastSpawnState();
            if (spawnState == null) {
                if (this.parity == EnumInfoParity.VANILLA) {
                    displayer.addFactToGroup(
                            DebugGroups.SPAWN_COUNTS, "Chunks", fact -> fact.value("N/A"));
                }
                return;
            }
            final Object2IntMap<MobCategory> counts = spawnState.getMobCategoryCounts();
            final int chunkCount = spawnState.getSpawnableChunkCount();
            displayer.addFactToGroup(
                    DebugGroups.SPAWN_COUNTS, "Chunks", fact -> fact.value(chunkCount));
            for (MobCategory category : MobCategory.values()) {
                final int count = counts.getInt(category);
                displayer.addFactToGroup(
                        DebugGroups.SPAWN_COUNTS, NAMES.get(category), fact -> fact.value(count));
            }
        }
    }
}
