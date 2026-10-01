package io.github.brainage04.debughudbackport.debug;

import io.github.brainage04.debughudbackport.debug.entries.DebugEntryChunkGeneration;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryChunkRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryChunkSourceStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryClientState;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryDetailedMemory;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryEntityRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryFps;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryLookingAt;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryLookingAtEntity;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryLookingAtEntityTags;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryMemory;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryParticleRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryPlayerSpeed;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryPosition;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntrySimplePerformanceImpactors;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntrySystemSpecs;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryTps;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryVersion;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryWorld;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import javax.annotation.Nullable;
import net.minecraft.resources.ResourceLocation;

/**
 * Every debug screen entry, keyed by the same ids 26.4 uses, and the built-in profiles. Entries
 * whose data 1.16.1 lacks (GPU utilization, sound cache, the debug renderers) are left out.
 */
public final class DebugScreenEntries {
    private static final Map<ResourceLocation, DebugScreenEntry> ENTRIES_BY_ID = new TreeMap<>();

    public static final ResourceLocation GAME_VERSION = register("game_version", new DebugEntryVersion(InfoParity.MODERN));
    public static final ResourceLocation FPS = register("fps", new DebugEntryFps(InfoParity.MODERN));
    public static final ResourceLocation TPS = register("tps", new DebugEntryTps(InfoParity.MODERN));
    public static final ResourceLocation MEMORY = register("memory", new DebugEntryMemory(InfoParity.MODERN));
    public static final ResourceLocation DETAILED_MEMORY = register("detailed_memory", new DebugEntryDetailedMemory());
    public static final ResourceLocation SYSTEM_SPECS = register("system_specs", new DebugEntrySystemSpecs(InfoParity.MODERN));
    public static final ResourceLocation LOOKING_AT_BLOCK_STATE = register("looking_at_block_state", new DebugEntryLookingAt.BlockStateInfo());
    public static final ResourceLocation LOOKING_AT_BLOCK_TAGS = register("looking_at_block_tags", new DebugEntryLookingAt.BlockTagInfo());
    public static final ResourceLocation LOOKING_AT_FLUID_STATE = register("looking_at_fluid_state", new DebugEntryLookingAt.FluidStateInfo());
    public static final ResourceLocation LOOKING_AT_FLUID_TAGS = register("looking_at_fluid_tags", new DebugEntryLookingAt.FluidTagInfo());
    public static final ResourceLocation LOOKING_AT_ENTITY = register("looking_at_entity", new DebugEntryLookingAtEntity(InfoParity.MODERN));
    public static final ResourceLocation LOOKING_AT_ENTITY_TAGS = register("looking_at_entity_tags", new DebugEntryLookingAtEntityTags());
    public static final ResourceLocation CHUNK_RENDER_STATS = register("chunk_render_stats", new DebugEntryChunkRenderStats(InfoParity.MODERN));
    public static final ResourceLocation CHUNK_GENERATION_STATS = register("chunk_generation_stats", new DebugEntryChunkGeneration());
    public static final ResourceLocation ENTITY_RENDER_STATS = register("entity_render_stats", new DebugEntryEntityRenderStats(InfoParity.MODERN));
    public static final ResourceLocation PARTICLE_RENDER_STATS = register("particle_render_stats", new DebugEntryParticleRenderStats(InfoParity.MODERN));
    public static final ResourceLocation CHUNK_SOURCE_STATS = register("chunk_source_stats", new DebugEntryChunkSourceStats(InfoParity.MODERN));
    public static final ResourceLocation PLAYER_POSITION = register("player_position", new DebugEntryPosition(InfoParity.MODERN));
    public static final ResourceLocation PLAYER_SECTION_POSITION = register("player_section_position", new DebugEntryPosition.Section());
    public static final ResourceLocation PLAYER_SPEED = register("player_speed", new DebugEntryPlayerSpeed());
    public static final ResourceLocation LIGHT_LEVELS = register("light_levels", new DebugEntryWorld.Light(InfoParity.MODERN));
    public static final ResourceLocation HEIGHTMAP = register("heightmap", new DebugEntryWorld.HeightmapInfo(InfoParity.MODERN));
    public static final ResourceLocation BIOME = register("biome", new DebugEntryWorld.Biome(InfoParity.MODERN));
    public static final ResourceLocation LOCAL_DIFFICULTY = register("local_difficulty", new DebugEntryWorld.LocalDifficulty(InfoParity.MODERN));
    public static final ResourceLocation DAY_COUNT = register("day_count", new DebugEntryWorld.DayCount(InfoParity.MODERN));
    public static final ResourceLocation ENTITY_SPAWN_COUNTS = register("entity_spawn_counts", new DebugEntryWorld.SpawnCounts(InfoParity.MODERN));
    public static final ResourceLocation SOUND_MOOD = register("sound_mood", new DebugEntryClientState.SoundMood(InfoParity.MODERN));
    public static final ResourceLocation POST_EFFECTS = register("post_effects", new DebugEntryClientState.PostEffects());
    public static final ResourceLocation SIMPLE_PERFORMANCE_IMPACTORS =
            register("simple_performance_impactors", new DebugEntrySimplePerformanceImpactors());

    private static final Map<DebugScreenProfile, Map<ResourceLocation, DebugScreenEntryStatus>> PROFILES =
            new EnumMap<>(DebugScreenProfile.class);

    static {
        Map<ResourceLocation, DebugScreenEntryStatus> defaultProfile = new LinkedHashMap<>();
        defaultProfile.put(GAME_VERSION, DebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(TPS, DebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(FPS, DebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(MEMORY, DebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(SYSTEM_SPECS, DebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(PLAYER_POSITION, DebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(PLAYER_SECTION_POSITION, DebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(SIMPLE_PERFORMANCE_IMPACTORS, DebugScreenEntryStatus.IN_OVERLAY);
        PROFILES.put(DebugScreenProfile.DEFAULT, Collections.unmodifiableMap(defaultProfile));

        Map<ResourceLocation, DebugScreenEntryStatus> performance = new LinkedHashMap<>();
        performance.put(TPS, DebugScreenEntryStatus.IN_OVERLAY);
        performance.put(FPS, DebugScreenEntryStatus.ALWAYS_ON);
        performance.put(MEMORY, DebugScreenEntryStatus.IN_OVERLAY);
        performance.put(SIMPLE_PERFORMANCE_IMPACTORS, DebugScreenEntryStatus.IN_OVERLAY);
        PROFILES.put(DebugScreenProfile.PERFORMANCE, Collections.unmodifiableMap(performance));
    }

    private DebugScreenEntries() {}

    private static ResourceLocation register(String path, DebugScreenEntry entry) {
        ResourceLocation id = new ResourceLocation(path);
        ENTRIES_BY_ID.put(id, entry);
        return id;
    }

    /** All entries, sorted by id. */
    public static Map<ResourceLocation, DebugScreenEntry> allEntries() {
        return Collections.unmodifiableMap(ENTRIES_BY_ID);
    }

    @Nullable
    public static DebugScreenEntry getEntry(ResourceLocation id) {
        return ENTRIES_BY_ID.get(id);
    }

    public static Map<ResourceLocation, DebugScreenEntryStatus> profile(DebugScreenProfile profile) {
        return PROFILES.get(profile);
    }
}
