package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.platform.GlUtil;
import java.util.ArrayList;
import java.util.Collections;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

/**
 * Tells the lines of vanilla 1.16.1's two F3 lists that the {@link EnumInfoParity#VANILLA} entries
 * account for from the ones they do not. The lists are what {@code getGameInformation} and {@code
 * getSystemInformation} return after every other mod has had its say. Vanilla prints each kind of
 * line ({@link EnumLine}) once, so the first line of a kind is the entries' and any further line of
 * that kind (a mod's addition that happens to start the same way) is shown as it is, as is every
 * line that is of no kind. A kind with no line in the lists is a line some mod removed: every fact
 * an entry prints from that line is left out ({@link Result#shows}), and the facts it prints from
 * other lines stay.
 *
 * <p>A line is recognised by its fixed text, or by the data it prints where that is the same string
 * the entries read (the frame rate line, the OpenGL strings). The entries read the same sources
 * vanilla prints each of these lines from, so recognising a line means its content is on screen in
 * the groups; a mod that rewrites the text of a vanilla line without changing where its value comes
 * from is the one case that is not covered.
 */
public final class VanillaLines {
    public enum EnumLine {
        VERSION,
        FPS,
        SERVER,
        CHUNK_STATISTICS,
        ENTITY_STATISTICS,
        PARTICLES,
        CLIENT_CHUNK_CACHE,
        SERVER_CHUNK_CACHE,
        FORCED_CHUNKS,
        XYZ,
        BLOCK,
        CHUNK,
        FACING,
        WAITING_FOR_CHUNK,
        OUTSIDE_OF_WORLD,
        CLIENT_LIGHT,
        SERVER_LIGHT,
        CLIENT_HEIGHTMAPS,
        SERVER_HEIGHTMAPS,
        BIOME,
        LOCAL_DIFFICULTY,
        SPAWN_COUNTS,
        SHADER,
        SOUNDS,
        CHUNK_RELATIVE,
        HELP_CHARTS,
        HELP_KEYS,
        JAVA,
        MEMORY,
        ALLOCATED,
        CPU,
        DISPLAY,
        GL_RENDERER,
        GL_VERSION,
        TARGETED_BLOCK,
        TARGETED_FLUID,
        TARGETED_ENTITY
    }

    public static final class Result {
        private final List<String> unaccounted;
        private final Set<EnumLine> present;

        Result(final List<String> unaccounted, final Set<EnumLine> present) {
            this.unaccounted = unaccounted;
            this.present = present;
        }

        public List<String> unaccounted() {
            return this.unaccounted;
        }

        public boolean shows(final EnumLine line) {
            return this.present.contains(line);
        }
    }

    private static final Pattern FPS = Pattern.compile("^\\d+ fps T: ");
    private static final Pattern SERVER = Pattern.compile("^\".*\" server, \\S+ tx, \\S+ rx$");
    private static final Pattern FORCED_CHUNKS = Pattern.compile("^\\S+ FC: \\d+$");
    private static final Pattern SOUNDS = Pattern.compile("^Sounds: .* \\(Mood \\d+%\\)$");
    private static final String TARGETED_BLOCK = ChatFormatting.UNDERLINE + "Targeted Block: ";
    private static final String TARGETED_FLUID = ChatFormatting.UNDERLINE + "Targeted Fluid: ";
    private static final String TARGETED_ENTITY = ChatFormatting.UNDERLINE + "Targeted Entity";

    private VanillaLines() {}

    public static Result classify(
            final Minecraft minecraft,
            final List<String> game,
            final List<String> system,
            final int blockBody,
            final int fluidBody) {
        final List<String> unaccounted = new ArrayList<>();
        final Set<EnumLine> present = EnumSet.noneOf(EnumLine.class);
        for (String line : game) {
            if (line.isEmpty()) {
                continue;
            }
            final EnumLine kind = gameLine(minecraft, line);
            if (kind == null || !present.add(kind)) {
                unaccounted.add(line);
            }
        }
        final String renderer = GlUtil.getRenderer();
        final String version = GlUtil.getOpenGLVersion();
        int body = 0;
        for (String line : system) {
            if (body > 0) {
                // The lines under a Targeted heading come from the block, fluid or entity itself.
                body--;
                continue;
            }
            if (line.isEmpty()) {
                continue;
            }
            final EnumLine kind = systemLine(line, renderer, version);
            if (kind == null || !present.add(kind)) {
                unaccounted.add(line);
            } else if (kind == EnumLine.TARGETED_BLOCK) {
                body = blockBody;
            } else if (kind == EnumLine.TARGETED_FLUID) {
                body = fluidBody;
            } else if (kind == EnumLine.TARGETED_ENTITY) {
                body = 1;
            }
        }
        return new Result(Collections.unmodifiableList(unaccounted), present);
    }

    private static EnumLine gameLine(final Minecraft minecraft, final String line) {
        if (line.equals(minecraft.fpsString) || FPS.matcher(line).find()) {
            return EnumLine.FPS;
        }
        if (line.startsWith("Minecraft ")) {
            return EnumLine.VERSION;
        }
        if (line.startsWith("Integrated server @ ") || SERVER.matcher(line).matches()) {
            return EnumLine.SERVER;
        }
        if (line.startsWith("C: ")) {
            return EnumLine.CHUNK_STATISTICS;
        }
        if (line.startsWith("E: ")) {
            return EnumLine.ENTITY_STATISTICS;
        }
        if (line.startsWith("P: ")) {
            return EnumLine.PARTICLES;
        }
        if (line.startsWith("Client Chunk Cache: ")) {
            return EnumLine.CLIENT_CHUNK_CACHE;
        }
        if (line.startsWith("ServerChunkCache: ")) {
            return EnumLine.SERVER_CHUNK_CACHE;
        }
        if (FORCED_CHUNKS.matcher(line).matches()) {
            return EnumLine.FORCED_CHUNKS;
        }
        if (line.startsWith("XYZ: ")) {
            return EnumLine.XYZ;
        }
        if (line.startsWith("Block: ")) {
            return EnumLine.BLOCK;
        }
        if (line.startsWith("Chunk: ")) {
            return EnumLine.CHUNK;
        }
        if (line.startsWith("Facing: ")) {
            return EnumLine.FACING;
        }
        if (line.equals("Waiting for chunk...")) {
            return EnumLine.WAITING_FOR_CHUNK;
        }
        if (line.equals("Outside of world...")) {
            return EnumLine.OUTSIDE_OF_WORLD;
        }
        if (line.startsWith("Client Light: ")) {
            return EnumLine.CLIENT_LIGHT;
        }
        if (line.startsWith("Server Light: ")) {
            return EnumLine.SERVER_LIGHT;
        }
        if (line.startsWith("CH ")) {
            return EnumLine.CLIENT_HEIGHTMAPS;
        }
        if (line.startsWith("SH ")) {
            return EnumLine.SERVER_HEIGHTMAPS;
        }
        if (line.startsWith("Biome: ")) {
            return EnumLine.BIOME;
        }
        if (line.startsWith("Local Difficulty: ")) {
            return EnumLine.LOCAL_DIFFICULTY;
        }
        if (line.startsWith("SC: ")) {
            return EnumLine.SPAWN_COUNTS;
        }
        if (line.startsWith("Shader: ")) {
            return EnumLine.SHADER;
        }
        if (SOUNDS.matcher(line).matches()) {
            return EnumLine.SOUNDS;
        }
        if (line.startsWith("Chunk-relative: ")) {
            return EnumLine.CHUNK_RELATIVE;
        }
        if (line.startsWith("Debug: Pie [shift]: ")) {
            return EnumLine.HELP_CHARTS;
        }
        if (line.equals("For help: press F3 + Q")) {
            return EnumLine.HELP_KEYS;
        }
        return null;
    }

    private static EnumLine systemLine(
            final String line, final String renderer, final String version) {
        if (line.startsWith("Java: ")) {
            return EnumLine.JAVA;
        }
        if (line.startsWith("Mem: ")) {
            return EnumLine.MEMORY;
        }
        if (line.startsWith("Allocated: ")) {
            return EnumLine.ALLOCATED;
        }
        if (line.startsWith("CPU: ")) {
            return EnumLine.CPU;
        }
        if (line.startsWith("Display: ")) {
            return EnumLine.DISPLAY;
        }
        if (line.startsWith(TARGETED_BLOCK)) {
            return EnumLine.TARGETED_BLOCK;
        }
        if (line.startsWith(TARGETED_FLUID)) {
            return EnumLine.TARGETED_FLUID;
        }
        if (line.equals(TARGETED_ENTITY)) {
            return EnumLine.TARGETED_ENTITY;
        }
        if (line.equals(renderer)) {
            return EnumLine.GL_RENDERER;
        }
        if (line.equals(version)) {
            return EnumLine.GL_VERSION;
        }
        return null;
    }
}
