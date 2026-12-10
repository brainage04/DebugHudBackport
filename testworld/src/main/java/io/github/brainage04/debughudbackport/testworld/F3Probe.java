package io.github.brainage04.debughudbackport.testworld;

import java.util.Iterator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.Predicate;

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

    private static boolean flag(final String flag) {
        final String value = System.getProperty("dhb.f3probe");
        return value != null && ("," + value + ",").contains("," + flag + ",");
    }

    private static void remove(
            final List<String> lines, final Map<String, Predicate<String>> removals) {
        for (Map.Entry<String, Predicate<String>> removal : removals.entrySet()) {
            if (flag(removal.getKey())) {
                final Iterator<String> iterator = lines.iterator();
                while (iterator.hasNext()) {
                    if (removal.getValue().test(iterator.next())) {
                        iterator.remove();
                    }
                }
            }
        }
    }

    public static void changeGameList(final List<String> lines) {
        remove(lines, GAME_REMOVALS);
        if (flag("addXyz")) {
            lines.add("XYZ: probe");
        }
        if (flag("addPlain")) {
            lines.add("Probe mod: game list");
        }
    }

    public static void changeSystemList(final List<String> lines) {
        remove(lines, SYSTEM_REMOVALS);
        if (flag("addCpu")) {
            lines.add("CPU: probe");
        }
    }

    public static void beginFrame() {
        FRAME.setLength(0);
        inFrame = true;
    }

    public static void drawn(final float x, final float y, final String text) {
        if (inFrame) {
            FRAME.append(String.format(Locale.ROOT, "%.1f\t%.1f\t%s%n", y, x, text));
        }
    }

    public static void endFrame() {
        inFrame = false;
        lastFrame = FRAME.toString();
    }

    public static String lastFrame() {
        return lastFrame;
    }
}
