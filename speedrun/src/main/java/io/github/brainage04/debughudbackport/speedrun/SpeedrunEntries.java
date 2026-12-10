package io.github.brainage04.debughudbackport.speedrun;

import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugEntrySelection;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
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
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

final class SpeedrunEntries implements IDebugEntrySelection {
    private final Map<ResourceLocation, IDebugScreenEntry> entries = new TreeMap<>();
    private final List<ResourceLocation> currentlyEnabled = new ArrayList<>();
    private long currentlyEnabledVersion;
    private boolean built;
    private boolean builtForReducedInfo;

    SpeedrunEntries() {
        this.register("game_version", new DebugEntryVersion(EnumInfoParity.VANILLA));
        this.register("fps", new DebugEntryFps(EnumInfoParity.VANILLA));
        this.register("tps", new DebugEntryTps(EnumInfoParity.VANILLA));
        this.register("memory", new DebugEntryMemory(EnumInfoParity.VANILLA));
        this.register("system_specs", new DebugEntrySystemSpecs(EnumInfoParity.VANILLA));
        this.register("looking_at_block_state", new DebugEntryLookingAt.BlockStateInfo());
        this.register("looking_at_block_tags", new DebugEntryLookingAt.BlockTagInfo());
        this.register("looking_at_fluid_state", new DebugEntryLookingAt.FluidStateInfo());
        this.register("looking_at_fluid_tags", new DebugEntryLookingAt.FluidTagInfo());
        this.register("looking_at_entity", new DebugEntryLookingAtEntity(EnumInfoParity.VANILLA));
        this.register("chunk_render_stats", new DebugEntryChunkRenderStats(EnumInfoParity.VANILLA));
        this.register(
                "entity_render_stats", new DebugEntryEntityRenderStats(EnumInfoParity.VANILLA));
        this.register(
                "particle_render_stats", new DebugEntryParticleRenderStats(EnumInfoParity.VANILLA));
        this.register("chunk_source_stats", new DebugEntryChunkSourceStats(EnumInfoParity.VANILLA));
        this.register("player_position", new DebugEntryPosition(EnumInfoParity.VANILLA));
        this.register("player_section_position", new DebugEntryPosition.Section());
        this.register("light_levels", new DebugEntryWorld.Light(EnumInfoParity.VANILLA));
        this.register("heightmap", new DebugEntryWorld.HeightmapInfo(EnumInfoParity.VANILLA));
        this.register("biome", new DebugEntryWorld.Biome(EnumInfoParity.VANILLA));
        this.register(
                "local_difficulty", new DebugEntryWorld.LocalDifficulty(EnumInfoParity.VANILLA));
        this.register("day_count", new DebugEntryWorld.DayCount(EnumInfoParity.VANILLA));
        this.register(
                "entity_spawn_counts", new DebugEntryWorld.SpawnCounts(EnumInfoParity.VANILLA));
        this.register("sound_mood", new DebugEntryClientState.SoundMood(EnumInfoParity.VANILLA));
        this.register("post_effects", new DebugEntryClientState.PostEffects());
    }

    private void register(final String path, final IDebugScreenEntry entry) {
        this.entries.put(new ResourceLocation(path), entry);
    }

    @Override
    public List<ResourceLocation> getCurrentlyEnabled() {
        this.refresh();
        return Collections.unmodifiableList(this.currentlyEnabled);
    }

    @Override
    public long getCurrentlyEnabledVersion() {
        this.refresh();
        return this.currentlyEnabledVersion;
    }

    @Nullable
    @Override
    public IDebugScreenEntry getEntry(final ResourceLocation id) {
        return this.entries.get(id);
    }

    private void refresh() {
        final boolean reducedInfo = Minecraft.getInstance().showOnlyReducedInfo();
        if (this.built && reducedInfo == this.builtForReducedInfo) {
            return;
        }
        this.currentlyEnabled.clear();
        for (Map.Entry<ResourceLocation, IDebugScreenEntry> entry : this.entries.entrySet()) {
            if (entry.getValue().isAllowed(reducedInfo)) {
                this.currentlyEnabled.add(entry.getKey());
            }
        }
        this.currentlyEnabledVersion++;
        this.builtForReducedInfo = reducedInfo;
        this.built = true;
    }
}
