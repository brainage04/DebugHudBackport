package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.BiomeSource;
import net.minecraft.world.level.biome.MultiNoiseBiomeSource;
import net.minecraft.world.level.chunk.ChunkGenerator;
import net.minecraft.world.level.chunk.LevelChunk;

/**
 * World generation inputs at the player's feet. 1.16.1 has no noise router, so where 26.4 lists
 * density-function values this shows the generator, biome source and, for multi-noise biome
 * sources (the Nether), the four climate noise values that pick the biome.
 */
public final class DebugEntryChunkGeneration implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Entity entity = Minecraft.getInstance().getCameraEntity();
        if (entity == null || !(serverOrClientLevel instanceof ServerLevel)) {
            return;
        }
        ChunkGenerator generator = ((ServerLevel) serverOrClientLevel).getChunkSource().getGenerator();
        BiomeSource biomeSource = generator.getBiomeSource();
        String generatorName = String.valueOf(Registry.CHUNK_GENERATOR.getKey(generator.codec()));
        String biomeSourceName = String.valueOf(Registry.BIOME_SOURCE.getKey(biomeSource.codec()));
        int seaLevel = generator.getSeaLevel();
        displayer.addFactToGroup(DebugGroups.CHUNK_GENERATION, "Generator", fact -> fact.value(generatorName));
        displayer.addFactToGroup(DebugGroups.CHUNK_GENERATION, "Biome Source", fact -> fact.value(biomeSourceName));
        displayer.addFactToGroup(DebugGroups.CHUNK_GENERATION, "Sea Level", fact -> fact.value(seaLevel));

        if (biomeSource instanceof MultiNoiseBiomeSource) {
            MultiNoiseBiomeSource multiNoise = (MultiNoiseBiomeSource) biomeSource;
            BlockPos pos = entity.blockPosition();
            // Biomes are sampled per 4x4x4 cell, like MultiNoiseBiomeSource.getNoiseBiome.
            int x = pos.getX() >> 2;
            int y = multiNoise.useY ? pos.getY() >> 2 : 0;
            int z = pos.getZ() >> 2;
            addNoise(displayer, "Temperature", multiNoise.temperatureNoise.getValue(x, y, z));
            addNoise(displayer, "Humidity", multiNoise.humidityNoise.getValue(x, y, z));
            addNoise(displayer, "Altitude", multiNoise.altitudeNoise.getValue(x, y, z));
            addNoise(displayer, "Weirdness", multiNoise.weirdnessNoise.getValue(x, y, z));
        }
    }

    private static void addNoise(DebugScreenDisplayer displayer, String name, double value) {
        displayer.addFactToGroup(DebugGroups.CHUNK_GENERATION, name, fact -> fact.formattedValue("%.3f", value));
    }
}
