package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaF3;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import it.unimi.dsi.fastutil.objects.Object2IntMap;
import java.util.EnumMap;
import java.util.Map;
import javax.annotation.Nullable;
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

/**
 * Entries describing the world at the camera entity's feet. In {@link InfoParity#VANILLA} mode
 * they follow vanilla 1.16.1's conditions: nothing until the camera's chunk has arrived on the
 * client (see {@link VanillaF3#showsBlockLines}). Their chunks come from the renderer's vanilla
 * chunk cache, which hands over the client chunk as the server chunk in multiplayer.
 */
public final class DebugEntryWorld {
    private DebugEntryWorld() {}

    public static final class Biome implements DebugScreenEntry {
        private final InfoParity parity;

        public Biome(InfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            if (!displayer.vanillaShows(Line.BIOME)) {
                return;
            }
            Minecraft minecraft = Minecraft.getInstance();
            Entity entity = minecraft.getCameraEntity();
            ClientLevel level = minecraft.level;
            if (entity == null || level == null) {
                return;
            }
            BlockPos feetPos = entity.blockPosition();
            if (Level.isOutsideBuildHeight(feetPos)) {
                return;
            }
            if (parity == InfoParity.VANILLA && !VanillaF3.showsBlockLines(level, feetPos, clientChunk)) {
                return;
            }
            ResourceLocation biome = Registry.BIOME.getKey(level.getBiome(feetPos));
            String name = biome == null ? "[unregistered]" : biome.toString();
            displayer.addFactToGroup(DebugGroups.POSITION, "Biome", fact -> fact.value(name));
        }
    }

    /**
     * {@link InfoParity#VANILLA} adds vanilla's Server Light, and shows "Outside of world..." or
     * "Waiting for chunk..." where vanilla does instead of the per-block lines. Each of those four
     * is its own vanilla line.
     */
    public static final class Light implements DebugScreenEntry {
        private final InfoParity parity;

        public Light(InfoParity parity) {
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
            ClientLevel level = minecraft.level;
            if (entity == null || level == null) {
                return;
            }
            BlockPos feetPos = entity.blockPosition();
            if (parity == InfoParity.VANILLA) {
                if (!level.hasChunkAt(feetPos)) {
                    if (displayer.vanillaShows(Line.OUTSIDE_OF_WORLD)) {
                        displayer.addToGroup(DebugGroups.MISC, "Outside of world...");
                    }
                    return;
                }
                if (clientChunk == null || clientChunk.isEmpty()) {
                    if (displayer.vanillaShows(Line.WAITING_FOR_CHUNK)) {
                        displayer.addToGroup(DebugGroups.MISC, "Waiting for chunk...");
                    }
                    return;
                }
            }
            if (displayer.vanillaShows(Line.CLIENT_LIGHT)) {
                int raw = level.getChunkSource().getLightEngine().getRawBrightness(feetPos, 0);
                int sky = level.getBrightness(LightLayer.SKY, feetPos);
                int block = level.getBrightness(LightLayer.BLOCK, feetPos);
                displayer.addFactToGroup(DebugGroups.MISC, parity == InfoParity.MODERN ? "Light" : "Client Light", fact -> fact.value(raw)
                        .text(" (")
                        .value(sky)
                        .text(" sky, ")
                        .value(block)
                        .text(" block)"));
            }
            if (parity == InfoParity.VANILLA && displayer.vanillaShows(Line.SERVER_LIGHT)) {
                if (serverChunk != null && serverOrClientLevel != null) {
                    LevelLightEngine lightEngine = serverOrClientLevel.getChunkSource().getLightEngine();
                    int serverSky = lightEngine.getLayerListener(LightLayer.SKY).getLightValue(feetPos);
                    int serverBlock = lightEngine.getLayerListener(LightLayer.BLOCK).getLightValue(feetPos);
                    displayer.addFactToGroup(DebugGroups.MISC, "Server Light", fact -> fact.value(serverSky)
                            .text(" sky, ")
                            .value(serverBlock)
                            .text(" block"));
                } else {
                    displayer.addFactToGroup(DebugGroups.MISC, "Server Light", fact -> fact.value("??")
                            .text(" sky, ")
                            .value("??")
                            .text(" block"));
                }
            }
        }
    }

    /**
     * {@link InfoParity#VANILLA} shows {@code ??} for every server heightmap until the server chunk
     * is known, as vanilla's SH line does. In multiplayer the renderer's vanilla chunk cache hands
     * over the client chunk as the server chunk; the heightmaps the client is not sent then read -1.
     *
     * <p>Vanilla prints the client heightmaps on one line ({@code CH}) and the server ones on
     * another ({@code SH}); a type on both is one fact here. With only one of the two lines in
     * vanilla's lists that fact shows the one value, named {@code (client)} or {@code (server)}.
     */
    public static final class HeightmapInfo implements DebugScreenEntry {
        private static final Map<Heightmap.Types, String> NAMES = new EnumMap<>(Heightmap.Types.class);

        static {
            NAMES.put(Heightmap.Types.WORLD_SURFACE_WG, "(WG) Surface");
            NAMES.put(Heightmap.Types.WORLD_SURFACE, "Surface");
            NAMES.put(Heightmap.Types.OCEAN_FLOOR_WG, "(WG) Ocean Floor");
            NAMES.put(Heightmap.Types.OCEAN_FLOOR, "Ocean Floor");
            NAMES.put(Heightmap.Types.MOTION_BLOCKING, "Motion");
            NAMES.put(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, "Motion (w/o Leaves)");
        }

        private final InfoParity parity;

        public HeightmapInfo(InfoParity parity) {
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
            if (entity == null || clientChunk == null || minecraft.level == null) {
                return;
            }
            if (clientChunk.isEmpty()) {
                // Not received yet: 1.16.1's placeholder chunk has no heightmaps.
                return;
            }
            BlockPos feetPos = entity.blockPosition();
            if (parity == InfoParity.VANILLA && !minecraft.level.hasChunkAt(feetPos)) {
                return;
            }
            boolean clientLine = displayer.vanillaShows(Line.CLIENT_HEIGHTMAPS);
            boolean serverLine = displayer.vanillaShows(Line.SERVER_HEIGHTMAPS);
            for (Heightmap.Types type : Heightmap.Types.values()) {
                // 1.16.1 chunks only keep the heightmaps they need: clients have the ones sent to
                // them and full server chunks drop the worldgen-only (WG) ones, so reading any other
                // type would hit a missing heightmap.
                boolean onClient = type.sendToClient() && clientLine;
                boolean onServer = serverChunk != null && type.keepAfterWorldgen() && serverLine;
                // Vanilla's SH line prints ?? for every server heightmap while the server chunk is unknown.
                boolean serverUnknown = parity == InfoParity.VANILLA && type.keepAfterWorldgen() && serverChunk == null && serverLine;
                boolean oneLine = type.sendToClient() && type.keepAfterWorldgen() && clientLine != serverLine;
                if (!onClient && !onServer) {
                    if (serverUnknown) {
                        displayer.addFactToGroup(DebugGroups.HEIGHTMAP, NAMES.get(type), fact -> {
                            fact.value("??");
                            if (oneLine) {
                                fact.text(" (server)");
                            }
                        });
                    }
                    continue;
                }
                int clientHeight = onClient ? clientChunk.getHeight(type, feetPos.getX(), feetPos.getZ()) : 0;
                int serverHeight = onServer ? serverChunk.getHeight(type, feetPos.getX(), feetPos.getZ()) : 0;
                displayer.addFactToGroup(DebugGroups.HEIGHTMAP, NAMES.get(type), fact -> {
                    if (serverUnknown) {
                        fact.value(clientHeight).text(" (client), ").value("??").text(" (server)");
                    } else if (onClient && onServer && clientHeight != serverHeight) {
                        fact.value(clientHeight).text(" (client), ").value(serverHeight).text(" (server)");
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
     * {@link InfoParity#VANILLA} computes it in multiplayer too, from the client level and chunk,
     * and with no inhabited time or moon brightness until the integrated server's chunk has loaded,
     * as vanilla does.
     */
    public static final class LocalDifficulty implements DebugScreenEntry {
        private final InfoParity parity;

        public LocalDifficulty(InfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            if (!displayer.vanillaShows(Line.LOCAL_DIFFICULTY)) {
                return;
            }
            Minecraft minecraft = Minecraft.getInstance();
            Entity entity = minecraft.getCameraEntity();
            if (entity == null || serverOrClientLevel == null || Level.isOutsideBuildHeight(entity.blockPosition())) {
                return;
            }
            DifficultyInstance difficulty;
            if (parity == InfoParity.VANILLA) {
                if (minecraft.level == null || !VanillaF3.showsBlockLines(minecraft.level, entity.blockPosition(), clientChunk)) {
                    return;
                }
                difficulty = new DifficultyInstance(
                        serverOrClientLevel.getDifficulty(),
                        serverOrClientLevel.getDayTime(),
                        serverChunk == null ? 0L : serverChunk.getInhabitedTime(),
                        serverChunk == null ? 0.0F : serverOrClientLevel.getMoonBrightness());
            } else {
                if (serverChunk == null || !(serverOrClientLevel instanceof ServerLevel)) {
                    return;
                }
                ServerLevel level = (ServerLevel) serverOrClientLevel;
                difficulty = new DifficultyInstance(
                        level.getDifficulty(), level.getDayTime(), serverChunk.getInhabitedTime(), level.getMoonBrightness());
            }
            displayer.addFactToGroup(DebugGroups.MISC, "Local Difficulty", fact -> fact
                    .formattedValue("%.2f", difficulty.getEffectiveDifficulty())
                    .text(" // ")
                    .formattedValue("%.2f", difficulty.getSpecialMultiplier()));
        }
    }

    /**
     * {@link InfoParity#VANILLA} shows the client's day only where vanilla's Local Difficulty line
     * (which carries it) appears: in the build height, once the camera's chunk has arrived.
     */
    public static final class DayCount implements DebugScreenEntry {
        private final InfoParity parity;

        public DayCount(InfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            if (!displayer.vanillaShows(Line.LOCAL_DIFFICULTY)) {
                return;
            }
            if (parity == InfoParity.VANILLA) {
                Minecraft minecraft = Minecraft.getInstance();
                Entity entity = minecraft.getCameraEntity();
                ClientLevel level = minecraft.level;
                if (entity == null
                        || level == null
                        || Level.isOutsideBuildHeight(entity.blockPosition())
                        || !VanillaF3.showsBlockLines(level, entity.blockPosition(), clientChunk)) {
                    return;
                }
                long day = level.getDayTime() / 24000L;
                displayer.addFactToGroup(DebugGroups.MISC, "Day", fact -> fact.value(day));
            } else if (serverOrClientLevel != null) {
                long day = serverOrClientLevel.getDayTime() / 24000L;
                displayer.addFactToGroup(DebugGroups.MISC, "Day", fact -> fact.value(day));
            }
        }
    }

    /** {@link InfoParity#VANILLA} shows vanilla's {@code SC: N/A} while the server has no spawn state yet. */
    public static final class SpawnCounts implements DebugScreenEntry {
        private static final Map<MobCategory, String> NAMES = new EnumMap<>(MobCategory.class);

        static {
            NAMES.put(MobCategory.MONSTER, "Monsters");
            NAMES.put(MobCategory.CREATURE, "Creatures");
            NAMES.put(MobCategory.AMBIENT, "Ambients");
            NAMES.put(MobCategory.WATER_CREATURE, "Water Creatures");
            NAMES.put(MobCategory.WATER_AMBIENT, "Water Ambients");
            NAMES.put(MobCategory.MISC, "Misc");
        }

        private final InfoParity parity;

        public SpawnCounts(InfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            if (!displayer.vanillaShows(Line.SPAWN_COUNTS)) {
                return;
            }
            if (Minecraft.getInstance().getCameraEntity() == null || !(serverOrClientLevel instanceof ServerLevel)) {
                return;
            }
            NaturalSpawner.SpawnState spawnState = ((ServerLevel) serverOrClientLevel).getChunkSource().getLastSpawnState();
            if (spawnState == null) {
                if (parity == InfoParity.VANILLA) {
                    displayer.addFactToGroup(DebugGroups.SPAWN_COUNTS, "Chunks", fact -> fact.value("N/A"));
                }
                return;
            }
            Object2IntMap<MobCategory> counts = spawnState.getMobCategoryCounts();
            int chunkCount = spawnState.getSpawnableChunkCount();
            displayer.addFactToGroup(DebugGroups.SPAWN_COUNTS, "Chunks", fact -> fact.value(chunkCount));
            for (MobCategory category : MobCategory.values()) {
                int count = counts.getInt(category);
                displayer.addFactToGroup(DebugGroups.SPAWN_COUNTS, NAMES.get(category), fact -> fact.value(count));
            }
        }
    }
}
