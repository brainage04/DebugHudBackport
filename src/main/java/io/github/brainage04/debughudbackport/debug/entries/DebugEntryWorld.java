package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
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

/** Entries describing the world at the camera entity's feet. */
public final class DebugEntryWorld {
    private DebugEntryWorld() {}

    public static final class Biome implements DebugScreenEntry {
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
            ResourceLocation biome = Registry.BIOME.getKey(level.getBiome(feetPos));
            String name = biome == null ? "[unregistered]" : biome.toString();
            displayer.addFactToGroup(DebugGroups.POSITION, "Biome", fact -> fact.value(name));
        }
    }

    public static final class Light implements DebugScreenEntry {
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
            int raw = level.getChunkSource().getLightEngine().getRawBrightness(feetPos, 0);
            int sky = level.getBrightness(LightLayer.SKY, feetPos);
            int block = level.getBrightness(LightLayer.BLOCK, feetPos);
            displayer.addFactToGroup(DebugGroups.MISC, "Light", fact -> fact.value(raw)
                    .text(" (")
                    .value(sky)
                    .text(" sky, ")
                    .value(block)
                    .text(" block)"));
        }
    }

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

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            Entity entity = Minecraft.getInstance().getCameraEntity();
            if (entity == null || clientChunk == null) {
                return;
            }
            if (clientChunk.isEmpty()) {
                // Not received yet: 1.16.1's placeholder chunk has no heightmaps.
                return;
            }
            BlockPos feetPos = entity.blockPosition();
            for (Heightmap.Types type : Heightmap.Types.values()) {
                // 1.16.1 chunks only keep the heightmaps they need: clients have the ones sent to
                // them and full server chunks drop the worldgen-only (WG) ones, so reading any other
                // type would hit a missing heightmap.
                boolean onClient = type.sendToClient();
                boolean onServer = serverChunk != null && type.keepAfterWorldgen();
                if (!onClient && !onServer) {
                    continue;
                }
                int clientHeight = onClient ? clientChunk.getHeight(type, feetPos.getX(), feetPos.getZ()) : 0;
                int serverHeight = onServer ? serverChunk.getHeight(type, feetPos.getX(), feetPos.getZ()) : 0;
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

    public static final class LocalDifficulty implements DebugScreenEntry {
        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            Entity entity = Minecraft.getInstance().getCameraEntity();
            if (entity == null || serverChunk == null || !(serverOrClientLevel instanceof ServerLevel)) {
                return;
            }
            if (Level.isOutsideBuildHeight(entity.blockPosition())) {
                return;
            }
            ServerLevel level = (ServerLevel) serverOrClientLevel;
            DifficultyInstance difficulty = new DifficultyInstance(
                    level.getDifficulty(), level.getDayTime(), serverChunk.getInhabitedTime(), level.getMoonBrightness());
            displayer.addFactToGroup(DebugGroups.MISC, "Local Difficulty", fact -> fact
                    .formattedValue("%.2f", difficulty.getEffectiveDifficulty())
                    .text(" // ")
                    .formattedValue("%.2f", difficulty.getSpecialMultiplier()));
        }
    }

    public static final class DayCount implements DebugScreenEntry {
        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            if (serverOrClientLevel != null) {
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
