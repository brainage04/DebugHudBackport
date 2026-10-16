package io.github.brainage04.debughudbackport.debug;

/** The groups of 26.4 Snapshot 2, with its titles, accent colours and preferred columns. */
public final class DebugGroups {
    public static final DebugGroup HELP = DebugGroup.titled("Help").build();
    public static final DebugGroup MISC = DebugGroup.titleless().build();
    public static final DebugGroup PRIORITY = DebugGroup.titleless().build();
    public static final DebugGroup LIGHT = DebugGroup.titled("Light").withAccentColor(0xFFFF00).build();
    public static final DebugGroup LOOKING_AT_BLOCK = DebugGroup.titled("Looking At Block").withAccentColor(0xCC00FF).build();
    public static final DebugGroup LOOKING_AT_FLUID = DebugGroup.titled("Looking At Fluid").withAccentColor(0xFFCC00).build();
    public static final DebugGroup LOOKING_AT_ENTITY = DebugGroup.titled("Looking At Entity").withAccentColor(0x00FFCC).build();
    public static final DebugGroup MEMORY = DebugGroup.titled("Memory")
            .withAccentColor(0xFF9900)
            .withPreferredColumn(DebugColumn.Side.RIGHT)
            .build();
    public static final DebugGroup POSITION = DebugGroup.titled("Position")
            .withAccentColor(0xFFFFFF)
            .withPreferredColumn(DebugColumn.Side.LEFT)
            .build();
    public static final DebugGroup CHUNK_RENDERING = DebugGroup.titled("Chunk Rendering").withAccentColor(0xF0B0A0).build();
    public static final DebugGroup PERFORMANCE_IMPACTORS = DebugGroup.titled("Performance Impactors")
            .withAccentColor(0x00FF00)
            .withPreferredColumn(DebugColumn.Side.RIGHT)
            .build();
    public static final DebugGroup SYSTEM_SPECS = DebugGroup.titled("System Specs")
            .withAccentColor(0xFF0000)
            .withPreferredColumn(DebugColumn.Side.RIGHT)
            .build();
    /** Lines other mods add to vanilla's F3 text, which only the speedrun edition shows (as they are). */
    public static final DebugGroup MODS = DebugGroup.titled("Mods").withAccentColor(0xAAAAAA).build();
    public static final DebugGroup HEIGHTMAP = DebugGroup.titled("Heightmap").withAccentColor(0x00AAFF).build();
    public static final DebugGroup CHUNK_GENERATION = DebugGroup.titled("Chunk Generation").withAccentColor(0x99FFAA).build();
    public static final DebugGroup SPAWN_COUNTS = DebugGroup.titled("Entity Spawn Counts").withAccentColor(0xFF4444).build();

    private DebugGroups() {}
}
