package io.github.brainage04.debughudbackport.speedrun;

import io.github.brainage04.debughudbackport.debug.DebugEntrySelection;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryChunkRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryChunkSourceStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryClientState;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryEntityRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryFps;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryLookingAt;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryLookingAtEntity;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryMemory;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryParticleRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryPosition;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntrySystemSpecs;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryTps;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryVersion;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryWorld;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * The speedrun edition's fixed entries: everything vanilla 1.16.1's F3 screen shows, and nothing
 * else. There is no configuration; entries are only drawn while F3 is open.
 */
final class SpeedrunEntries implements DebugEntrySelection {
    private final Map<ResourceLocation, DebugScreenEntry> entries = new TreeMap<>();
    private final List<ResourceLocation> currentlyEnabled = new ArrayList<>();
    private long currentlyEnabledVersion;
    private boolean built;
    private boolean builtForReducedInfo;

    SpeedrunEntries() {
        register("game_version", new DebugEntryVersion(InfoParity.VANILLA), Line.VERSION);
        register("fps", new DebugEntryFps(InfoParity.VANILLA), Line.FPS);
        register("tps", new DebugEntryTps(InfoParity.VANILLA), Line.SERVER);
        register("memory", new DebugEntryMemory(InfoParity.VANILLA), Line.MEMORY, Line.ALLOCATED);
        register("system_specs", new DebugEntrySystemSpecs(InfoParity.VANILLA), Line.JAVA, Line.CPU, Line.DISPLAY, Line.GL_RENDERER, Line.GL_VERSION);
        register("looking_at_block_state", new DebugEntryLookingAt.BlockStateInfo(), Line.TARGETED_BLOCK);
        register("looking_at_block_tags", new DebugEntryLookingAt.BlockTagInfo(), Line.TARGETED_BLOCK);
        register("looking_at_fluid_state", new DebugEntryLookingAt.FluidStateInfo(), Line.TARGETED_FLUID);
        register("looking_at_fluid_tags", new DebugEntryLookingAt.FluidTagInfo(), Line.TARGETED_FLUID);
        register("looking_at_entity", new DebugEntryLookingAtEntity(InfoParity.VANILLA), Line.TARGETED_ENTITY);
        register("chunk_render_stats", new DebugEntryChunkRenderStats(InfoParity.VANILLA), Line.CHUNK_STATISTICS);
        register("entity_render_stats", new DebugEntryEntityRenderStats(InfoParity.VANILLA), Line.ENTITY_STATISTICS);
        register("particle_render_stats", new DebugEntryParticleRenderStats(InfoParity.VANILLA), Line.PARTICLES);
        register("chunk_source_stats", new DebugEntryChunkSourceStats(InfoParity.VANILLA), Line.CLIENT_CHUNK_CACHE, Line.SERVER_CHUNK_CACHE);
        register("player_position", new DebugEntryPosition(InfoParity.VANILLA), Line.XYZ, Line.BLOCK, Line.CHUNK, Line.FACING, Line.FORCED_CHUNKS);
        register("player_section_position", new DebugEntryPosition.Section(), Line.CHUNK, Line.CHUNK_RELATIVE);
        register("light_levels", new DebugEntryWorld.Light(InfoParity.VANILLA), Line.CLIENT_LIGHT, Line.SERVER_LIGHT);
        register("heightmap", new DebugEntryWorld.HeightmapInfo(InfoParity.VANILLA), Line.CLIENT_HEIGHTMAPS, Line.SERVER_HEIGHTMAPS);
        register("biome", new DebugEntryWorld.Biome(InfoParity.VANILLA), Line.BIOME);
        register("local_difficulty", new DebugEntryWorld.LocalDifficulty(InfoParity.VANILLA), Line.LOCAL_DIFFICULTY);
        register("day_count", new DebugEntryWorld.DayCount(InfoParity.VANILLA), Line.LOCAL_DIFFICULTY);
        register("entity_spawn_counts", new DebugEntryWorld.SpawnCounts(InfoParity.VANILLA), Line.SPAWN_COUNTS);
        register("sound_mood", new DebugEntryClientState.SoundMood(InfoParity.VANILLA), Line.SOUNDS);
        register("post_effects", new DebugEntryClientState.PostEffects(), Line.SHADER);
    }

    /** {@code lines}: the kinds of vanilla line the entry prints; it is left out when the lists have none of them. */
    private void register(String path, DebugScreenEntry entry, Line... lines) {
        entries.put(new ResourceLocation(path), new LineGatedEntry(entry, lines));
    }

    @Override
    public List<ResourceLocation> getCurrentlyEnabled() {
        refresh();
        return Collections.unmodifiableList(currentlyEnabled);
    }

    @Override
    public long getCurrentlyEnabledVersion() {
        refresh();
        return currentlyEnabledVersion;
    }

    @Nullable
    @Override
    public DebugScreenEntry getEntry(ResourceLocation id) {
        return entries.get(id);
    }

    /** Entries that reduced debug info hides come and go with it, as in vanilla. */
    private void refresh() {
        boolean reducedInfo = Minecraft.getInstance().showOnlyReducedInfo();
        if (built && reducedInfo == builtForReducedInfo) {
            return;
        }
        currentlyEnabled.clear();
        for (Map.Entry<ResourceLocation, DebugScreenEntry> entry : entries.entrySet()) {
            if (entry.getValue().isAllowed(reducedInfo)) {
                currentlyEnabled.add(entry.getKey());
            }
        }
        currentlyEnabledVersion++;
        builtForReducedInfo = reducedInfo;
        built = true;
    }
}
