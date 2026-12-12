package io.github.brainage04.debughudbackport.input;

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
