package io.github.brainage04.debughudbackport.input;

/**
 * Whether F3 counts as held for debug key combinations, as 26.4's {@code keyDebugModifier} key
 * mapping does: set when F3 is pressed (and again by each of its key repeats), cleared when F3 is
 * released, and cleared whenever a screen is opened, because that releases every key mapping. So
 * with F3 held, the F3+F6 that opens the debug options screen leaves the modifier cleared, and
 * nothing counts as a combination until F3 is pressed again or repeats.
 */
public final class DebugModifier {
    private static boolean down;

    private DebugModifier() {}

    public static boolean isDown() {
        return down;
    }

    public static void set(final boolean down) {
        DebugModifier.down = down;
    }
}
