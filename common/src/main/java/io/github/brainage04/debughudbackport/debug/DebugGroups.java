package io.github.brainage04.debughudbackport.debug;

public final class DebugGroups {

    private static final int LIGHT_ACCENT = 0xFFFF00;
    private static final int LOOKING_AT_BLOCK_ACCENT = 0xCC00FF;
    private static final int LOOKING_AT_FLUID_ACCENT = 0xFFCC00;
    private static final int LOOKING_AT_ENTITY_ACCENT = 0x00FFCC;
    private static final int MEMORY_ACCENT = 0xFF9900;
    private static final int POSITION_ACCENT = 0xFFFFFF;
    private static final int CHUNK_RENDERING_ACCENT = 0xF0B0A0;
    private static final int PERFORMANCE_IMPACTORS_ACCENT = 0x00FF00;
    private static final int SYSTEM_SPECS_ACCENT = 0xFF0000;
    private static final int MODS_ACCENT = 0xAAAAAA;
    private static final int HEIGHTMAP_ACCENT = 0x00AAFF;
    private static final int CHUNK_GENERATION_ACCENT = 0x99FFAA;
    private static final int SPAWN_COUNTS_ACCENT = 0xFF4444;
    public static final DebugGroup HELP = DebugGroup.titled("Help").build();
    public static final DebugGroup MISC = DebugGroup.titleless().build();
    public static final DebugGroup PRIORITY = DebugGroup.titleless().build();
    public static final DebugGroup LIGHT =
            DebugGroup.titled("Light").withAccentColor(LIGHT_ACCENT).build();
    public static final DebugGroup LOOKING_AT_BLOCK =
            DebugGroup.titled("Looking At Block").withAccentColor(LOOKING_AT_BLOCK_ACCENT).build();
    public static final DebugGroup LOOKING_AT_FLUID =
            DebugGroup.titled("Looking At Fluid").withAccentColor(LOOKING_AT_FLUID_ACCENT).build();
    public static final DebugGroup LOOKING_AT_ENTITY =
            DebugGroup.titled("Looking At Entity")
                    .withAccentColor(LOOKING_AT_ENTITY_ACCENT)
                    .build();
    public static final DebugGroup MEMORY =
            DebugGroup.titled("Memory")
                    .withAccentColor(MEMORY_ACCENT)
                    .withPreferredColumn(DebugColumn.EnumSide.RIGHT)
                    .build();
    public static final DebugGroup POSITION =
            DebugGroup.titled("Position")
                    .withAccentColor(POSITION_ACCENT)
                    .withPreferredColumn(DebugColumn.EnumSide.LEFT)
                    .build();
    public static final DebugGroup CHUNK_RENDERING =
            DebugGroup.titled("Chunk Rendering").withAccentColor(CHUNK_RENDERING_ACCENT).build();
    public static final DebugGroup PERFORMANCE_IMPACTORS =
            DebugGroup.titled("Performance Impactors")
                    .withAccentColor(PERFORMANCE_IMPACTORS_ACCENT)
                    .withPreferredColumn(DebugColumn.EnumSide.RIGHT)
                    .build();
    public static final DebugGroup SYSTEM_SPECS =
            DebugGroup.titled("System Specs")
                    .withAccentColor(SYSTEM_SPECS_ACCENT)
                    .withPreferredColumn(DebugColumn.EnumSide.RIGHT)
                    .build();

    /**
     * Lines other mods add to vanilla's F3 text, which only the speedrun edition shows (as they
     * are).
     */
    public static final DebugGroup MODS =
            DebugGroup.titled("Mods").withAccentColor(MODS_ACCENT).build();

    public static final DebugGroup HEIGHTMAP =
            DebugGroup.titled("Heightmap").withAccentColor(HEIGHTMAP_ACCENT).build();
    public static final DebugGroup CHUNK_GENERATION =
            DebugGroup.titled("Chunk Generation").withAccentColor(CHUNK_GENERATION_ACCENT).build();
    public static final DebugGroup SPAWN_COUNTS =
            DebugGroup.titled("Entity Spawn Counts").withAccentColor(SPAWN_COUNTS_ACCENT).build();

    private DebugGroups() {}
}
