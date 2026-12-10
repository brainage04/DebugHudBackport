package io.github.brainage04.debughudbackport.debug;

import io.github.brainage04.debughudbackport.debug.entries.DebugEntryChunkGeneration;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryChunkRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryChunkSourceStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryClientState;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryDetailedMemory;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryEntityRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryFps;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryGpuUtilization;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryLookingAt;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryLookingAtEntity;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryLookingAtEntityTags;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryMemory;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryNoop;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryParticleRenderStats;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryPlayerSpeed;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryPosition;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryRenderer;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntrySimplePerformanceImpactors;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntrySoundCache;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntrySystemSpecs;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryTps;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryVersion;
import io.github.brainage04.debughudbackport.debug.entries.DebugEntryWorld;
import io.github.brainage04.debughudbackport.debug.render.RendererAvailability;
import java.util.Collections;
import java.util.EnumMap;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.TreeMap;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class DebugScreenEntries {
    private static final Map<ResourceLocation, IDebugScreenEntry> ENTRIES_BY_ID = new TreeMap<>();

    public static final ResourceLocation GAME_VERSION =
            register("game_version", new DebugEntryVersion(EnumInfoParity.MODERN));
    public static final ResourceLocation FPS =
            register("fps", new DebugEntryFps(EnumInfoParity.MODERN));
    public static final ResourceLocation TPS =
            register("tps", new DebugEntryTps(EnumInfoParity.MODERN));
    public static final ResourceLocation MEMORY =
            register("memory", new DebugEntryMemory(EnumInfoParity.MODERN));
    public static final ResourceLocation DETAILED_MEMORY =
            register("detailed_memory", new DebugEntryDetailedMemory());
    public static final ResourceLocation SYSTEM_SPECS =
            register("system_specs", new DebugEntrySystemSpecs(EnumInfoParity.MODERN));
    public static final ResourceLocation LOOKING_AT_BLOCK_STATE =
            register("looking_at_block_state", new DebugEntryLookingAt.BlockStateInfo());
    public static final ResourceLocation LOOKING_AT_BLOCK_TAGS =
            register("looking_at_block_tags", new DebugEntryLookingAt.BlockTagInfo());
    public static final ResourceLocation LOOKING_AT_FLUID_STATE =
            register("looking_at_fluid_state", new DebugEntryLookingAt.FluidStateInfo());
    public static final ResourceLocation LOOKING_AT_FLUID_TAGS =
            register("looking_at_fluid_tags", new DebugEntryLookingAt.FluidTagInfo());
    public static final ResourceLocation LOOKING_AT_ENTITY =
            register("looking_at_entity", new DebugEntryLookingAtEntity(EnumInfoParity.MODERN));
    public static final ResourceLocation LOOKING_AT_ENTITY_TAGS =
            register("looking_at_entity_tags", new DebugEntryLookingAtEntityTags());
    public static final ResourceLocation CHUNK_RENDER_STATS =
            register("chunk_render_stats", new DebugEntryChunkRenderStats(EnumInfoParity.MODERN));
    public static final ResourceLocation CHUNK_GENERATION_STATS =
            register("chunk_generation_stats", new DebugEntryChunkGeneration());
    public static final ResourceLocation ENTITY_RENDER_STATS =
            register("entity_render_stats", new DebugEntryEntityRenderStats(EnumInfoParity.MODERN));
    public static final ResourceLocation PARTICLE_RENDER_STATS =
            register(
                    "particle_render_stats",
                    new DebugEntryParticleRenderStats(EnumInfoParity.MODERN));
    public static final ResourceLocation CHUNK_SOURCE_STATS =
            register("chunk_source_stats", new DebugEntryChunkSourceStats(EnumInfoParity.MODERN));
    public static final ResourceLocation PLAYER_POSITION =
            register("player_position", new DebugEntryPosition(EnumInfoParity.MODERN));
    public static final ResourceLocation PLAYER_SECTION_POSITION =
            register("player_section_position", new DebugEntryPosition.Section());
    public static final ResourceLocation PLAYER_SPEED =
            register("player_speed", new DebugEntryPlayerSpeed());
    public static final ResourceLocation LIGHT_LEVELS =
            register("light_levels", new DebugEntryWorld.Light(EnumInfoParity.MODERN));
    public static final ResourceLocation HEIGHTMAP =
            register("heightmap", new DebugEntryWorld.HeightmapInfo(EnumInfoParity.MODERN));
    public static final ResourceLocation BIOME =
            register("biome", new DebugEntryWorld.Biome(EnumInfoParity.MODERN));
    public static final ResourceLocation LOCAL_DIFFICULTY =
            register(
                    "local_difficulty", new DebugEntryWorld.LocalDifficulty(EnumInfoParity.MODERN));
    public static final ResourceLocation DAY_COUNT =
            register("day_count", new DebugEntryWorld.DayCount(EnumInfoParity.MODERN));
    public static final ResourceLocation ENTITY_SPAWN_COUNTS =
            register("entity_spawn_counts", new DebugEntryWorld.SpawnCounts(EnumInfoParity.MODERN));
    public static final ResourceLocation SOUND_MOOD =
            register("sound_mood", new DebugEntryClientState.SoundMood(EnumInfoParity.MODERN));
    public static final ResourceLocation SOUND_CACHE =
            register("sound_cache", new DebugEntrySoundCache());
    public static final ResourceLocation POST_EFFECTS =
            register("post_effects", new DebugEntryClientState.PostEffects());
    public static final ResourceLocation ENTITY_HITBOXES =
            register("entity_hitboxes", new DebugEntryNoop());
    public static final ResourceLocation CHUNK_BORDERS =
            register("chunk_borders", new DebugEntryNoop());
    public static final ResourceLocation THREE_DIMENSIONAL_CROSSHAIR =
            register("3d_crosshair", new DebugEntryNoop());
    public static final ResourceLocation CHUNK_SECTION_PATHS =
            register(
                    "chunk_section_paths",
                    new DebugEntryRenderer(
                            "chunk_section_paths", RendererAvailability::sectionPaths));
    public static final ResourceLocation GPU_UTILIZATION =
            register("gpu_utilization", new DebugEntryGpuUtilization());
    public static final ResourceLocation SIMPLE_PERFORMANCE_IMPACTORS =
            register("simple_performance_impactors", new DebugEntrySimplePerformanceImpactors());
    public static final ResourceLocation CHUNK_SECTION_OCTREE =
            register(
                    "chunk_section_octree",
                    new DebugEntryRenderer(
                            "chunk_section_octree", RendererAvailability::sectionGraph));
    public static final ResourceLocation VISUALIZE_WATER_LEVELS =
            register("visualize_water_levels", new DebugEntryNoop());
    public static final ResourceLocation VISUALIZE_HEIGHTMAP =
            register("visualize_heightmap", new DebugEntryNoop());
    public static final ResourceLocation VISUALIZE_COLLISION_BOXES =
            register("visualize_collision_boxes", new DebugEntryNoop());
    public static final ResourceLocation VISUALIZE_ENTITY_SUPPORTING_BLOCKS =
            register("visualize_entity_supporting_blocks", new DebugEntryNoop());
    public static final ResourceLocation VISUALIZE_BLOCK_LIGHT_LEVELS =
            register(
                    "visualize_block_light_levels",
                    new DebugEntryRenderer(
                            "visualize_block_light_levels",
                            RendererAvailability::lightSectionLabels));
    public static final ResourceLocation VISUALIZE_SKY_LIGHT_LEVELS =
            register(
                    "visualize_sky_light_levels",
                    new DebugEntryRenderer(
                            "visualize_sky_light_levels",
                            RendererAvailability::lightSectionLabels));
    public static final ResourceLocation VISUALIZE_SOLID_FACES =
            register("visualize_solid_faces", new DebugEntryNoop());
    public static final ResourceLocation VISUALIZE_CHUNKS_ON_SERVER =
            register("visualize_chunks_on_server", new DebugEntryNoop());
    public static final ResourceLocation VISUALIZE_SKY_LIGHT_SECTIONS =
            register(
                    "visualize_sky_light_sections",
                    new DebugEntryRenderer(
                            "visualize_sky_light_sections", RendererAvailability::lightSections));
    public static final ResourceLocation CHUNK_SECTION_VISIBILITY =
            register(
                    "chunk_section_visibility",
                    new DebugEntryRenderer(
                            "chunk_section_visibility", RendererAvailability::sectionGraph));

    private static final Map<
                    EnumDebugScreenProfile, Map<ResourceLocation, EnumDebugScreenEntryStatus>>
            PROFILES = new EnumMap<>(EnumDebugScreenProfile.class);

    static {
        final Map<ResourceLocation, EnumDebugScreenEntryStatus> defaultProfile =
                new LinkedHashMap<>();
        defaultProfile.put(THREE_DIMENSIONAL_CROSSHAIR, EnumDebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(GAME_VERSION, EnumDebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(TPS, EnumDebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(FPS, EnumDebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(MEMORY, EnumDebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(SYSTEM_SPECS, EnumDebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(PLAYER_POSITION, EnumDebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(PLAYER_SECTION_POSITION, EnumDebugScreenEntryStatus.IN_OVERLAY);
        defaultProfile.put(SIMPLE_PERFORMANCE_IMPACTORS, EnumDebugScreenEntryStatus.IN_OVERLAY);
        PROFILES.put(EnumDebugScreenProfile.DEFAULT, Collections.unmodifiableMap(defaultProfile));

        final Map<ResourceLocation, EnumDebugScreenEntryStatus> performance = new LinkedHashMap<>();
        performance.put(TPS, EnumDebugScreenEntryStatus.IN_OVERLAY);
        performance.put(FPS, EnumDebugScreenEntryStatus.ALWAYS_ON);
        performance.put(GPU_UTILIZATION, EnumDebugScreenEntryStatus.IN_OVERLAY);
        performance.put(MEMORY, EnumDebugScreenEntryStatus.IN_OVERLAY);
        performance.put(SIMPLE_PERFORMANCE_IMPACTORS, EnumDebugScreenEntryStatus.IN_OVERLAY);
        PROFILES.put(EnumDebugScreenProfile.PERFORMANCE, Collections.unmodifiableMap(performance));
    }

    private DebugScreenEntries() {}

    private static ResourceLocation register(final String path, final IDebugScreenEntry entry) {
        final ResourceLocation id = new ResourceLocation(path);
        ENTRIES_BY_ID.put(id, entry);
        return id;
    }

    public static Map<ResourceLocation, IDebugScreenEntry> allEntries() {
        return Collections.unmodifiableMap(ENTRIES_BY_ID);
    }

    @Nullable
    public static IDebugScreenEntry getEntry(final ResourceLocation id) {
        return ENTRIES_BY_ID.get(id);
    }

    public static Map<ResourceLocation, EnumDebugScreenEntryStatus> profile(
            final EnumDebugScreenProfile profile) {
        return PROFILES.get(profile);
    }
}
