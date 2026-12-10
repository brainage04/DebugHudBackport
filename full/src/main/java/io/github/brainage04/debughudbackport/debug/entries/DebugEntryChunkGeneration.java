package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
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
import org.jetbrains.annotations.Nullable;

/**
 * World generation inputs at the player's feet. 1.16.1 has no noise router, so where 26.4 lists
 * density-function values this shows the generator, biome source and, for multi-noise biome sources
 * (the Nether), the four climate noise values that pick the biome.
 */
public final class DebugEntryChunkGeneration implements IDebugScreenEntry {
    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final Entity entity = Minecraft.getInstance().getCameraEntity();
        if (entity == null || !(serverOrClientLevel instanceof ServerLevel)) {
            return;
        }
        final ChunkGenerator generator =
                ((ServerLevel) serverOrClientLevel).getChunkSource().getGenerator();
        final BiomeSource biomeSource = generator.getBiomeSource();
        final String generatorName =
                String.valueOf(Registry.CHUNK_GENERATOR.getKey(generator.codec()));
        final String biomeSourceName =
                String.valueOf(Registry.BIOME_SOURCE.getKey(biomeSource.codec()));
        final int seaLevel = generator.getSeaLevel();
        displayer.addFactToGroup(
                DebugGroups.CHUNK_GENERATION, "Generator", fact -> fact.value(generatorName));
        displayer.addFactToGroup(
                DebugGroups.CHUNK_GENERATION, "Biome Source", fact -> fact.value(biomeSourceName));
        displayer.addFactToGroup(
                DebugGroups.CHUNK_GENERATION, "Sea Level", fact -> fact.value(seaLevel));

        if (biomeSource instanceof MultiNoiseBiomeSource) {
            final MultiNoiseBiomeSource multiNoise = (MultiNoiseBiomeSource) biomeSource;
            final BlockPos pos = entity.blockPosition();
            // Biomes are sampled per 4x4x4 cell, like MultiNoiseBiomeSource.getNoiseBiome.
            final int x = pos.getX() >> 2;
            final int y = multiNoise.useY ? pos.getY() >> 2 : 0;
            final int z = pos.getZ() >> 2;
            addNoise(displayer, "Temperature", multiNoise.temperatureNoise.getValue(x, y, z));
            addNoise(displayer, "Humidity", multiNoise.humidityNoise.getValue(x, y, z));
            addNoise(displayer, "Altitude", multiNoise.altitudeNoise.getValue(x, y, z));
            addNoise(displayer, "Weirdness", multiNoise.weirdnessNoise.getValue(x, y, z));
        }
    }

    private static void addNoise(
            final IDebugScreenDisplayer displayer, final String name, final double value) {
        displayer.addFactToGroup(
                DebugGroups.CHUNK_GENERATION, name, fact -> fact.formattedValue("%.3f", value));
    }
}
