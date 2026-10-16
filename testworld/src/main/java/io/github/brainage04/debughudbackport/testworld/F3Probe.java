package io.github.brainage04.debughudbackport.testworld;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

/**
 * Changes vanilla's F3 lists the way other mods do, so that the speedrun edition's handling of
 * them can be tried: {@code -Ddhb.f3probe=<flag>[,<flag>]} (or the bridge's {@code probe} request,
 * which sets the same property while the game runs).
 * <ul>
 * <li>{@code remove<Line>} removes that one vanilla line: {@code removeXyz}, {@code removeBlock},
 * {@code removeChunk}, {@code removeChunkRelative} (reduced debug info), {@code removeFacing},
 * {@code removeForcedChunks}, {@code removeClientLight}, {@code removeServerLight},
 * {@code removeClientHeightmaps}, {@code removeServerHeightmaps}, {@code removeBiome},
 * {@code removeLocalDifficulty} and {@code removeWaiting} ({@code Waiting for chunk...}) in the game
 * list, {@code removeJava}, {@code removeMem}, {@code removeAllocated}, {@code removeCpu} and
 * {@code removeDisplay} in the system list;</li>
 * <li>{@code addCpu} (a second line that starts like a vanilla one, in the system list),
 * {@code addXyz} (the same in the game list) and {@code addPlain} (a line of no vanilla kind).</li>
 * </ul>
 * It also records every string a debug overlay frame draws ({@link #lastFrame}), whether vanilla's
 * text or the speedrun edition's boxes, for the bridge's {@code f3text} request. Plain Java 8;
 * called from {@code DebugScreenOverlayProbeMixin} and {@code FontProbeMixin}, on the render thread.
 */
public final class F3Probe {
    private static final Map<String, Predicate<String>> GAME_REMOVALS = new LinkedHashMap<>();
    private static final Map<String, Predicate<String>> SYSTEM_REMOVALS = new LinkedHashMap<>();
    private static final StringBuilder FRAME = new StringBuilder();
    private static boolean inFrame;
    private static volatile String lastFrame = "";

    static {
        GAME_REMOVALS.put("removeXyz", line -> line.startsWith("XYZ: "));
        GAME_REMOVALS.put("removeBlock", line -> line.startsWith("Block: "));
        GAME_REMOVALS.put("removeChunk", line -> line.startsWith("Chunk: "));
        GAME_REMOVALS.put("removeChunkRelative", line -> line.startsWith("Chunk-relative: "));
        GAME_REMOVALS.put("removeWaiting", line -> line.equals("Waiting for chunk..."));
        GAME_REMOVALS.put("removeFacing", line -> line.startsWith("Facing: "));
        GAME_REMOVALS.put("removeForcedChunks", line -> line.contains(" FC: "));
        GAME_REMOVALS.put("removeClientLight", line -> line.startsWith("Client Light: "));
        GAME_REMOVALS.put("removeServerLight", line -> line.startsWith("Server Light: "));
        GAME_REMOVALS.put("removeClientHeightmaps", line -> line.startsWith("CH "));
        GAME_REMOVALS.put("removeServerHeightmaps", line -> line.startsWith("SH "));
        GAME_REMOVALS.put("removeBiome", line -> line.startsWith("Biome: "));
        GAME_REMOVALS.put("removeLocalDifficulty", line -> line.startsWith("Local Difficulty: "));
        SYSTEM_REMOVALS.put("removeJava", line -> line.startsWith("Java: "));
        SYSTEM_REMOVALS.put("removeMem", line -> line.startsWith("Mem: "));
        SYSTEM_REMOVALS.put("removeAllocated", line -> line.startsWith("Allocated: "));
        SYSTEM_REMOVALS.put("removeCpu", line -> line.startsWith("CPU: "));
        SYSTEM_REMOVALS.put("removeDisplay", line -> line.startsWith("Display: "));
    }

    private F3Probe() {}

    private static boolean flag(String flag) {
        String value = System.getProperty("dhb.f3probe");
        return value != null && ("," + value + ",").contains("," + flag + ",");
    }

    private static void remove(List<String> lines, Map<String, Predicate<String>> removals) {
        for (Map.Entry<String, Predicate<String>> removal : removals.entrySet()) {
            if (flag(removal.getKey())) {
                Iterator<String> iterator = lines.iterator();
                while (iterator.hasNext()) {
                    if (removal.getValue().test(iterator.next())) {
                        iterator.remove();
                    }
                }
            }
        }
    }

    /** Applies the flags to what {@code getGameInformation} returned. */
    public static void changeGameList(List<String> lines) {
        remove(lines, GAME_REMOVALS);
        if (flag("addXyz")) {
            lines.add("XYZ: probe");
        }
        if (flag("addPlain")) {
            lines.add("Probe mod: game list");
        }
    }

    /** Applies the flags to what {@code getSystemInformation} returned. */
    public static void changeSystemList(List<String> lines) {
        remove(lines, SYSTEM_REMOVALS);
        if (flag("addCpu")) {
            lines.add("CPU: probe");
        }
    }

    /** The debug overlay starts drawing a frame. */
    public static void beginFrame() {
        FRAME.setLength(0);
        inFrame = true;
    }

    /** The font draws a string; kept while a debug overlay frame is being drawn. */
    public static void drawn(float x, float y, String text) {
        if (inFrame) {
            FRAME.append(String.format(Locale.ROOT, "%.1f\t%.1f\t%s%n", y, x, text));
        }
    }

    /** The debug overlay finished a frame. */
    public static void endFrame() {
        inFrame = false;
        lastFrame = FRAME.toString();
    }

    /** What the last completed debug overlay frame drew, one {@code y<TAB>x<TAB>text} line per string. */
    public static String lastFrame() {
        return lastFrame;
    }
}
