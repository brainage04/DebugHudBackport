package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.platform.GlUtil;
import java.util.ArrayList;
import java.util.List;
import java.util.regex.Pattern;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;

/**
 * Tells the lines of vanilla 1.16.1's two F3 lists that the {@link InfoParity#VANILLA} entries
 * account for from the ones they do not. The lists are what {@code getGameInformation} and
 * {@code getSystemInformation} return after every other mod has had its say, so a line that is not
 * one of vanilla's own (a renderer mod's version line, a mod's extra statistics) is shown as it is.
 *
 * <p>A vanilla line is recognised by its fixed text, or by the data it prints where that is the
 * same string the entries read (the frame rate line, the OpenGL strings). The entries read the
 * same sources vanilla prints each of these lines from, so recognising a line means its content is
 * on screen in the groups; a mod that rewrites a vanilla line's text without changing its source
 * is the one case that is not covered.
 */
public final class VanillaLines {
    private static final String[] GAME_PREFIXES = {
        "Minecraft ", "Integrated server @ ", "C: ", "E: ", "P: ", "Client Chunk Cache: ", "ServerChunkCache: ",
        "XYZ: ", "Block: ", "Chunk: ", "Facing: ", "Client Light: ", "Server Light: ", "CH ", "SH ", "Biome: ",
        "Local Difficulty: ", "SC: ", "Shader: ", "Chunk-relative: ", "Debug: Pie [shift]: ",
    };
    private static final String[] GAME_LINES = {"Waiting for chunk...", "Outside of world...", "For help: press F3 + Q"};
    private static final Pattern FPS = Pattern.compile("^\\d+ fps T: ");
    private static final Pattern SERVER = Pattern.compile("^\".*\" server, \\S+ tx, \\S+ rx$");
    private static final Pattern FORCED_CHUNKS = Pattern.compile("^\\S+ FC: \\d+$");
    private static final Pattern SOUNDS = Pattern.compile("^Sounds: .* \\(Mood \\d+%\\)$");
    private static final String[] SYSTEM_PREFIXES = {"Java: ", "Mem: ", "Allocated: ", "CPU: ", "Display: "};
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
     * @return the non-empty lines that are none of vanilla's own, game list first
     */
    public static List<String> unaccounted(Minecraft minecraft, List<String> game, List<String> system, int blockBody, int fluidBody) {
        List<String> extras = new ArrayList<>();
        for (String line : game) {
            if (!line.isEmpty() && !isGameLine(minecraft, line)) {
                extras.add(line);
            }
        }
        String renderer = GlUtil.getRenderer();
        String version = GlUtil.getOpenGLVersion();
        int body = 0;
        for (String line : system) {
            if (body > 0) {
                // The lines under a Targeted heading come from the block, fluid or entity itself.
                body--;
            } else if (line.isEmpty()) {
                continue;
            } else if (line.startsWith(TARGETED_BLOCK)) {
                body = blockBody;
            } else if (line.startsWith(TARGETED_FLUID)) {
                body = fluidBody;
            } else if (line.equals(TARGETED_ENTITY)) {
                body = 1;
            } else if (!startsWithAny(line, SYSTEM_PREFIXES) && !line.equals(renderer) && !line.equals(version)) {
                extras.add(line);
            }
        }
        return extras;
    }

    private static boolean isGameLine(Minecraft minecraft, String line) {
        if (startsWithAny(line, GAME_PREFIXES) || line.equals(minecraft.fpsString)) {
            return true;
        }
        for (String known : GAME_LINES) {
            if (line.equals(known)) {
                return true;
            }
        }
        return FPS.matcher(line).find()
                || SERVER.matcher(line).matches()
                || FORCED_CHUNKS.matcher(line).matches()
                || SOUNDS.matcher(line).matches();
    }

    private static boolean startsWithAny(String line, String[] prefixes) {
        for (String prefix : prefixes) {
            if (line.startsWith(prefix)) {
                return true;
            }
        }
        return false;
    }
}
