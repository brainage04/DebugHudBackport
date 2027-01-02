package io.github.brainage04.debughudbackport.debug;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import net.minecraft.resources.ResourceLocation;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

final class DebugScreenEntryListTest {

    private static final ResourceLocation FPS = new ResourceLocation("fps");
    private static final ResourceLocation MEMORY = new ResourceLocation("memory");
    private static final ResourceLocation GAME_VERSION = new ResourceLocation("game_version");
    private static final ResourceLocation ENTITY_HITBOXES = new ResourceLocation("entity_hitboxes");

    @Test
    void missingFileUsesDefaultProfile(final @TempDir Path directory) {
        final DebugScreenEntryList entries =
                new DebugScreenEntryList(directory.resolve("config/debughudbackport.json"));
        assertTrue(entries.isUsingProfile(EnumDebugScreenProfile.DEFAULT));
        assertEquals(EnumDebugScreenEntryStatus.IN_OVERLAY, entries.getStatus(FPS));
        assertEquals(EnumDebugScreenEntryStatus.NEVER, entries.getStatus(ENTITY_HITBOXES));
    }

    @Test
    void loadsPerformanceProfile(final @TempDir Path directory) throws IOException {
        final Path file = directory.resolve("debughudbackport.json");
        Files.write(file, "{\"profile\":\"performance\"}".getBytes(StandardCharsets.UTF_8));
        final DebugScreenEntryList entries = new DebugScreenEntryList(file);
        assertTrue(entries.isUsingProfile(EnumDebugScreenProfile.PERFORMANCE));
        assertEquals(EnumDebugScreenEntryStatus.ALWAYS_ON, entries.getStatus(FPS));
        assertEquals(EnumDebugScreenEntryStatus.IN_OVERLAY, entries.getStatus(MEMORY));
        assertEquals(EnumDebugScreenEntryStatus.NEVER, entries.getStatus(GAME_VERSION));
    }

    @Test
    void savesAndReloadsCustomProfile(final @TempDir Path directory) throws IOException {
        final Path file = directory.resolve("nested/config/debughudbackport.json");
        Files.createDirectories(file.getParent());
        Files.write(
                file,
                "{\"custom\":{\"minecraft:fps\":\"alwaysOn\",\"minecraft:memory\":\"never\"}}"
                        .getBytes(StandardCharsets.UTF_8));
        final DebugScreenEntryList entries = new DebugScreenEntryList(file);
        assertFalse(entries.isUsingProfile(EnumDebugScreenProfile.DEFAULT));
        assertFalse(entries.isUsingProfile(EnumDebugScreenProfile.PERFORMANCE));
        assertEquals(EnumDebugScreenEntryStatus.ALWAYS_ON, entries.getStatus(FPS));
        assertEquals(EnumDebugScreenEntryStatus.NEVER, entries.getStatus(MEMORY));

        entries.setStatus(GAME_VERSION, EnumDebugScreenEntryStatus.IN_OVERLAY);
        final DebugScreenEntryList reloaded = new DebugScreenEntryList(file);
        assertFalse(reloaded.isUsingProfile(EnumDebugScreenProfile.DEFAULT));
        assertEquals(EnumDebugScreenEntryStatus.ALWAYS_ON, reloaded.getStatus(FPS));
        assertEquals(EnumDebugScreenEntryStatus.NEVER, reloaded.getStatus(MEMORY));
        assertEquals(EnumDebugScreenEntryStatus.IN_OVERLAY, reloaded.getStatus(GAME_VERSION));
    }

    @Test
    void createsParentDirectoryWhenSaving(final @TempDir Path directory) {
        final Path file = directory.resolve("a/b/c/debughudbackport.json");
        final DebugScreenEntryList entries = new DebugScreenEntryList(file);
        entries.setStatus(FPS, EnumDebugScreenEntryStatus.ALWAYS_ON);
        assertTrue(Files.isRegularFile(file));
        assertEquals(
                EnumDebugScreenEntryStatus.ALWAYS_ON,
                new DebugScreenEntryList(file).getStatus(FPS));
    }

    @Test
    void emptyCustomProfileIsPreserved(final @TempDir Path directory) throws IOException {
        final Path file = directory.resolve("debughudbackport.json");
        Files.write(file, "{\"custom\":{}}".getBytes(StandardCharsets.UTF_8));
        final DebugScreenEntryList entries = new DebugScreenEntryList(file);
        assertFalse(entries.isUsingProfile(EnumDebugScreenProfile.DEFAULT));
        assertEquals(EnumDebugScreenEntryStatus.NEVER, entries.getStatus(FPS));
    }

    @Test
    void corruptFilesFallBackToDefaultProfile(final @TempDir Path directory) throws IOException {
        final Path file = directory.resolve("debughudbackport.json");
        final String[] corrupt = {
            "",
            "{",
            "[]",
            "{\"profile\":",
            "{\"profile\":null}",
            "{\"profile\":3}",
            "{\"profile\":\"unknown\"}",
            "{\"profile\":[\"performance\"]}",
            "{\"custom\":{\"minecraft:fps\":[\"alwaysOn\"]}}",
            "{\"custom\":null}",
            "{\"custom\":[]}",
            "{\"custom\":{\"minecraft:fps\":\"sometimes\"}}",
            "{\"custom\":{\"bad id!\":\"never\"}}"
        };
        for (final String content : corrupt) {
            Files.write(file, content.getBytes(StandardCharsets.UTF_8));
            final DebugScreenEntryList entries = new DebugScreenEntryList(file);
            assertTrue(entries.isUsingProfile(EnumDebugScreenProfile.DEFAULT), content);
            assertEquals(EnumDebugScreenEntryStatus.IN_OVERLAY, entries.getStatus(FPS), content);
        }
    }

    @Test
    void toggleUsesImplicitNeverStatus(final @TempDir Path directory) {
        final DebugScreenEntryList entries =
                new DebugScreenEntryList(directory.resolve("profile.json"));
        assertEquals(
                EnumDebugScreenEntryStatus.IN_OVERLAY,
                DebugScreenEntryList.toggledStatus(entries.getStatus(ENTITY_HITBOXES), true));
        assertEquals(
                EnumDebugScreenEntryStatus.ALWAYS_ON,
                DebugScreenEntryList.toggledStatus(entries.getStatus(ENTITY_HITBOXES), false));
    }

    @Test
    void toggleFollowsOverlayState() {
        assertEquals(
                EnumDebugScreenEntryStatus.NEVER,
                DebugScreenEntryList.toggledStatus(EnumDebugScreenEntryStatus.ALWAYS_ON, true));
        assertEquals(
                EnumDebugScreenEntryStatus.NEVER,
                DebugScreenEntryList.toggledStatus(EnumDebugScreenEntryStatus.ALWAYS_ON, false));
        assertEquals(
                EnumDebugScreenEntryStatus.NEVER,
                DebugScreenEntryList.toggledStatus(EnumDebugScreenEntryStatus.IN_OVERLAY, true));
        assertEquals(
                EnumDebugScreenEntryStatus.ALWAYS_ON,
                DebugScreenEntryList.toggledStatus(EnumDebugScreenEntryStatus.IN_OVERLAY, false));
        assertEquals(
                EnumDebugScreenEntryStatus.IN_OVERLAY,
                DebugScreenEntryList.toggledStatus(EnumDebugScreenEntryStatus.NEVER, true));
        assertEquals(
                EnumDebugScreenEntryStatus.ALWAYS_ON,
                DebugScreenEntryList.toggledStatus(EnumDebugScreenEntryStatus.NEVER, false));
    }
}
