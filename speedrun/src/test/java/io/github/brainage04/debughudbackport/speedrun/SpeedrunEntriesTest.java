package io.github.brainage04.debughudbackport.speedrun;

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;

import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;

final class SpeedrunEntriesTest {

    @Test
    void showsOnlyVanillaInformation() {
        final SpeedrunEntries entries = new SpeedrunEntries();
        final String[] expected = {
            "game_version",
            "fps",
            "tps",
            "memory",
            "system_specs",
            "looking_at_block_state",
            "looking_at_block_tags",
            "looking_at_fluid_state",
            "looking_at_fluid_tags",
            "looking_at_entity",
            "chunk_render_stats",
            "entity_render_stats",
            "particle_render_stats",
            "chunk_source_stats",
            "player_position",
            "player_section_position",
            "light_levels",
            "heightmap",
            "biome",
            "local_difficulty",
            "day_count",
            "entity_spawn_counts",
            "sound_mood",
            "post_effects"
        };
        for (final String path : expected) {
            assertNotNull(entries.getEntry(new ResourceLocation(path)), path);
        }
        final String[] fullOnly = {
            "3d_crosshair",
            "chunk_borders",
            "entity_hitboxes",
            "chunk_section_paths",
            "chunk_section_visibility",
            "chunk_section_octree",
            "gpu_utilization",
            "detailed_memory",
            "looking_at_entity_tags",
            "chunk_generation_stats",
            "player_speed",
            "simple_performance_impactors",
            "sound_cache",
            "visualize_water_levels",
            "visualize_heightmap",
            "visualize_collision_boxes",
            "visualize_entity_supporting_blocks",
            "visualize_block_light_levels",
            "visualize_sky_light_levels",
            "visualize_solid_faces",
            "visualize_chunks_on_server",
            "visualize_sky_light_sections"
        };
        for (final String path : fullOnly) {
            assertNull(entries.getEntry(new ResourceLocation(path)), path);
        }
    }
}
