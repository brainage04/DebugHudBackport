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
 * Tells the lines of vanilla 1.16.1's two F3 lists that the {@link InfoParity#VANILLA} entries
 * account for from the ones they do not. The lists are what {@code getGameInformation} and
 * {@code getSystemInformation} return after every other mod has had its say. Vanilla prints each
 * kind of line ({@link Line}) once, so the first line of a kind is the entries' and any further
 * line of that kind (a mod's addition that happens to start the same way) is shown as it is, as
 * is every line that is of no kind. A kind with no line in the lists is a line some mod removed:
 * every fact an entry prints from that line is left out ({@link Result#shows}), and the facts it
 * prints from other lines stay.
 *
 * <p>A line is recognised by its fixed text, or by the data it prints where that is the same
 * string the entries read (the frame rate line, the OpenGL strings). The entries read the same
 * sources vanilla prints each of these lines from, so recognising a line means its content is on
 * screen in the groups; a mod that rewrites the text of a vanilla line without changing where its
 * value comes from is the one case that is not covered.
 */
public final class VanillaLines {
    /** The kinds of line vanilla prints, each at most once per list. */
    public enum Line {
        VERSION, FPS, SERVER, CHUNK_STATISTICS, ENTITY_STATISTICS, PARTICLES, CLIENT_CHUNK_CACHE, SERVER_CHUNK_CACHE,
        FORCED_CHUNKS, XYZ, BLOCK, CHUNK, FACING, WAITING_FOR_CHUNK, OUTSIDE_OF_WORLD, CLIENT_LIGHT, SERVER_LIGHT,
        CLIENT_HEIGHTMAPS, SERVER_HEIGHTMAPS, BIOME, LOCAL_DIFFICULTY, SPAWN_COUNTS, SHADER, SOUNDS, CHUNK_RELATIVE,
        HELP_CHARTS, HELP_KEYS, JAVA, MEMORY, ALLOCATED, CPU, DISPLAY, GL_RENDERER, GL_VERSION, TARGETED_BLOCK,
        TARGETED_FLUID, TARGETED_ENTITY
    }

    /** What the lists hold: the lines no entry accounts for, and the kinds of line that are there. */
    public static final class Result {
        private final List<String> unaccounted;
        private final Set<Line> present;

        Result(List<String> unaccounted, Set<Line> present) {
            this.unaccounted = unaccounted;
            this.present = present;
        }

        /** The non-empty lines that are not vanilla's own or that repeat one, game list first. */
        public List<String> unaccounted() {
            return unaccounted;
        }

        /**
         * Whether the lists have a line of this kind. An entry prints each fact only when the
         * line vanilla prints it on is there; a line vanilla lacks naturally (no integrated
         * server, a chunk that has not arrived) is the entry's own business, not this.
         */
        public boolean shows(Line line) {
            return present.contains(line);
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

    /**
     * @param game the lines of the game information list, in order
     * @param system the lines of the system information list, in order
     * @param blockBody how many lines vanilla prints under {@code Targeted Block}: the block id,
     *     its properties and its tags
     * @param fluidBody the same for {@code Targeted Fluid}
     */
    public static Result classify(Minecraft minecraft, List<String> game, List<String> system, int blockBody, int fluidBody) {
        List<String> unaccounted = new ArrayList<>();
        Set<Line> present = EnumSet.noneOf(Line.class);
        for (String line : game) {
            if (line.isEmpty()) {
                continue;
            }
            Line kind = gameLine(minecraft, line);
            if (kind == null || !present.add(kind)) {
                unaccounted.add(line);
            }
        }
        String renderer = GlUtil.getRenderer();
        String version = GlUtil.getOpenGLVersion();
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
            Line kind = systemLine(line, renderer, version);
            if (kind == null || !present.add(kind)) {
                unaccounted.add(line);
            } else if (kind == Line.TARGETED_BLOCK) {
                body = blockBody;
            } else if (kind == Line.TARGETED_FLUID) {
                body = fluidBody;
            } else if (kind == Line.TARGETED_ENTITY) {
                body = 1;
            }
        }
        return new Result(Collections.unmodifiableList(unaccounted), present);
    }

    private static Line gameLine(Minecraft minecraft, String line) {
        if (line.equals(minecraft.fpsString) || FPS.matcher(line).find()) {
            return Line.FPS;
        }
        if (line.startsWith("Minecraft ")) return Line.VERSION;
        if (line.startsWith("Integrated server @ ") || SERVER.matcher(line).matches()) return Line.SERVER;
        if (line.startsWith("C: ")) return Line.CHUNK_STATISTICS;
        if (line.startsWith("E: ")) return Line.ENTITY_STATISTICS;
        if (line.startsWith("P: ")) return Line.PARTICLES;
        if (line.startsWith("Client Chunk Cache: ")) return Line.CLIENT_CHUNK_CACHE;
        if (line.startsWith("ServerChunkCache: ")) return Line.SERVER_CHUNK_CACHE;
        if (FORCED_CHUNKS.matcher(line).matches()) return Line.FORCED_CHUNKS;
        if (line.startsWith("XYZ: ")) return Line.XYZ;
        if (line.startsWith("Block: ")) return Line.BLOCK;
        if (line.startsWith("Chunk: ")) return Line.CHUNK;
        if (line.startsWith("Facing: ")) return Line.FACING;
        if (line.equals("Waiting for chunk...")) return Line.WAITING_FOR_CHUNK;
        if (line.equals("Outside of world...")) return Line.OUTSIDE_OF_WORLD;
        if (line.startsWith("Client Light: ")) return Line.CLIENT_LIGHT;
        if (line.startsWith("Server Light: ")) return Line.SERVER_LIGHT;
        if (line.startsWith("CH ")) return Line.CLIENT_HEIGHTMAPS;
        if (line.startsWith("SH ")) return Line.SERVER_HEIGHTMAPS;
        if (line.startsWith("Biome: ")) return Line.BIOME;
        if (line.startsWith("Local Difficulty: ")) return Line.LOCAL_DIFFICULTY;
        if (line.startsWith("SC: ")) return Line.SPAWN_COUNTS;
        if (line.startsWith("Shader: ")) return Line.SHADER;
        if (SOUNDS.matcher(line).matches()) return Line.SOUNDS;
        if (line.startsWith("Chunk-relative: ")) return Line.CHUNK_RELATIVE;
        if (line.startsWith("Debug: Pie [shift]: ")) return Line.HELP_CHARTS;
        if (line.equals("For help: press F3 + Q")) return Line.HELP_KEYS;
        return null;
    }

    private static Line systemLine(String line, String renderer, String version) {
        if (line.startsWith("Java: ")) return Line.JAVA;
        if (line.startsWith("Mem: ")) return Line.MEMORY;
        if (line.startsWith("Allocated: ")) return Line.ALLOCATED;
        if (line.startsWith("CPU: ")) return Line.CPU;
        if (line.startsWith("Display: ")) return Line.DISPLAY;
        if (line.startsWith(TARGETED_BLOCK)) return Line.TARGETED_BLOCK;
        if (line.startsWith(TARGETED_FLUID)) return Line.TARGETED_FLUID;
        if (line.equals(TARGETED_ENTITY)) return Line.TARGETED_ENTITY;
        if (line.equals(renderer)) return Line.GL_RENDERER;
        if (line.equals(version)) return Line.GL_VERSION;
        return null;
    }
}
