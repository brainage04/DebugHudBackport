package io.github.brainage04.debughudbackport.speedrun;

import io.github.brainage04.debughudbackport.debug.DebugEntrySelection;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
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
        register("game_version", new DebugEntryVersion(InfoParity.VANILLA));
        register("fps", new DebugEntryFps(InfoParity.VANILLA));
        register("tps", new DebugEntryTps(InfoParity.VANILLA));
        register("memory", new DebugEntryMemory(InfoParity.VANILLA));
        register("system_specs", new DebugEntrySystemSpecs(InfoParity.VANILLA));
        register("looking_at_block_state", new DebugEntryLookingAt.BlockStateInfo());
        register("looking_at_block_tags", new DebugEntryLookingAt.BlockTagInfo());
        register("looking_at_fluid_state", new DebugEntryLookingAt.FluidStateInfo());
        register("looking_at_fluid_tags", new DebugEntryLookingAt.FluidTagInfo());
        register("looking_at_entity", new DebugEntryLookingAtEntity(InfoParity.VANILLA));
        register("chunk_render_stats", new DebugEntryChunkRenderStats(InfoParity.VANILLA));
        register("entity_render_stats", new DebugEntryEntityRenderStats(InfoParity.VANILLA));
        register("particle_render_stats", new DebugEntryParticleRenderStats(InfoParity.VANILLA));
        register("chunk_source_stats", new DebugEntryChunkSourceStats(InfoParity.VANILLA));
        register("player_position", new DebugEntryPosition(InfoParity.VANILLA));
        register("player_section_position", new DebugEntryPosition.Section());
        register("light_levels", new DebugEntryWorld.Light(InfoParity.VANILLA));
        register("heightmap", new DebugEntryWorld.HeightmapInfo(InfoParity.VANILLA));
        register("biome", new DebugEntryWorld.Biome(InfoParity.VANILLA));
        register("local_difficulty", new DebugEntryWorld.LocalDifficulty(InfoParity.VANILLA));
        register("day_count", new DebugEntryWorld.DayCount(InfoParity.VANILLA));
        register("entity_spawn_counts", new DebugEntryWorld.SpawnCounts(InfoParity.VANILLA));
        register("sound_mood", new DebugEntryClientState.SoundMood(InfoParity.VANILLA));
        register("post_effects", new DebugEntryClientState.PostEffects());
    }

    /** Every entry prints each fact only if vanilla's lists still have the line it comes from ({@code DebugScreenDisplayer#vanillaShows}). */
    private void register(String path, DebugScreenEntry entry) {
        entries.put(new ResourceLocation(path), entry);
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
