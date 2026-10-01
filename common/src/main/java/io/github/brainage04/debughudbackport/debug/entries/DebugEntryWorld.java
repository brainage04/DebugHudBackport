package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaF3;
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
 * client (see {@link VanillaF3#showsBlockLines}), and the client chunk standing in for the server
 * chunk in multiplayer.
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
     * "Waiting for chunk..." where vanilla does instead of the per-block lines.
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
                    displayer.addToGroup(DebugGroups.MISC, "Outside of world...");
                    return;
                }
                if (clientChunk == null || clientChunk.isEmpty()) {
                    displayer.addToGroup(DebugGroups.MISC, "Waiting for chunk...");
                    return;
                }
            }
            int raw = level.getChunkSource().getLightEngine().getRawBrightness(feetPos, 0);
            int sky = level.getBrightness(LightLayer.SKY, feetPos);
            int block = level.getBrightness(LightLayer.BLOCK, feetPos);
            displayer.addFactToGroup(DebugGroups.MISC, parity == InfoParity.MODERN ? "Light" : "Client Light", fact -> fact.value(raw)
                    .text(" (")
                    .value(sky)
                    .text(" sky, ")
                    .value(block)
                    .text(" block)"));
            if (parity == InfoParity.VANILLA) {
                LevelChunk server = VanillaF3.serverChunk(clientChunk, serverChunk);
                if (server != null && serverOrClientLevel != null) {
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
     * {@link InfoParity#VANILLA} reads the server heightmaps from the client chunk in multiplayer,
     * as vanilla does (the ones the client is not sent read -1), and shows {@code ??} for them
     * until the integrated server's chunk has loaded.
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
            LevelChunk server = parity == InfoParity.VANILLA ? VanillaF3.serverChunk(clientChunk, serverChunk) : serverChunk;
            for (Heightmap.Types type : Heightmap.Types.values()) {
                // 1.16.1 chunks only keep the heightmaps they need: clients have the ones sent to
                // them and full server chunks drop the worldgen-only (WG) ones, so reading any other
                // type would hit a missing heightmap.
                boolean onClient = type.sendToClient();
                boolean onServer = server != null && type.keepAfterWorldgen();
                if (!onClient && !onServer) {
                    if (parity == InfoParity.VANILLA && type.keepAfterWorldgen()) {
                        displayer.addFactToGroup(DebugGroups.HEIGHTMAP, NAMES.get(type), fact -> fact.value("??"));
                    }
                    continue;
                }
                int clientHeight = onClient ? clientChunk.getHeight(type, feetPos.getX(), feetPos.getZ()) : 0;
                int serverHeight = onServer ? server.getHeight(type, feetPos.getX(), feetPos.getZ()) : 0;
                displayer.addFactToGroup(DebugGroups.HEIGHTMAP, NAMES.get(type), fact -> {
                    if (onClient && onServer && clientHeight != serverHeight) {
                        fact.value(clientHeight).text(" (client), ").value(serverHeight).text(" (server)");
                    } else if (onClient) {
                        fact.value(clientHeight);
                    } else {
                        fact.value(serverHeight);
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
                LevelChunk server = VanillaF3.serverChunk(clientChunk, serverChunk);
                difficulty = new DifficultyInstance(
                        serverOrClientLevel.getDifficulty(),
                        serverOrClientLevel.getDayTime(),
                        server == null ? 0L : server.getInhabitedTime(),
                        server == null ? 0.0F : serverOrClientLevel.getMoonBrightness());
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

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            if (Minecraft.getInstance().getCameraEntity() == null || !(serverOrClientLevel instanceof ServerLevel)) {
                return;
            }
            NaturalSpawner.SpawnState spawnState = ((ServerLevel) serverOrClientLevel).getChunkSource().getLastSpawnState();
            if (spawnState == null) {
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
