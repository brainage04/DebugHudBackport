package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import net.minecraft.client.CloudStatus;
import net.minecraft.client.GraphicsStatus;
import net.minecraft.client.Minecraft;
import net.minecraft.client.Options;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

/**
 * The video settings that cost the most. 26.4 lists OIT, clouds, biome blend, texture filtering and
 * multi-draw; 1.16.1's equivalents are the graphics mode (Fabulous! is its transparency shader),
 * clouds, biome blend and mipmap levels.
 */
public final class DebugEntrySimplePerformanceImpactors implements IDebugScreenEntry {
    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final Options options = Minecraft.getInstance().options;
        final String graphics = graphicsName(options.graphicsMode);
        final String clouds =
                options.renderClouds == CloudStatus.OFF
                        ? "Off"
                        : options.renderClouds == CloudStatus.FAST ? "Fast" : "Fancy";
        final int biomeBlend = options.biomeBlendRadius;
        final int mipmaps = options.mipmapLevels;
        displayer.addFactToGroup(
                DebugGroups.PERFORMANCE_IMPACTORS, "Graphics", fact -> fact.value(graphics));
        displayer.addFactToGroup(
                DebugGroups.PERFORMANCE_IMPACTORS, "Clouds", fact -> fact.value(clouds));
        displayer.addFactToGroup(
                DebugGroups.PERFORMANCE_IMPACTORS, "Biome Blend", fact -> fact.value(biomeBlend));
        displayer.addFactToGroup(
                DebugGroups.PERFORMANCE_IMPACTORS, "Mipmaps", fact -> fact.value(mipmaps));
    }

    private static String graphicsName(final GraphicsStatus status) {
        switch (status) {
            case FAST:
                return "Fast";
            case FANCY:
                return "Fancy";
            default:
                return "Fabulous!";
        }
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
