package io.github.brainage04.debughudbackport.input;

import org.lwjgl.glfw.GLFW;

/**
 * The F3 combinations that 26.4 runs while a screen is open (its game mode switcher, F3+F4, needs
 * no screen, and F3+F and F3+Q do not exist there). The keys, with 1.16.1's names for what they do:
 * A reload chunks, B hitboxes, C copy location, D clear chat, G chunk borders, H advanced tooltips,
 * I copy the looked-at block or entity as a command, N spectator, P pause on lost focus, T reload
 * resource packs, 1 and 2 profiler and fps charts, and F6 the debug options screen.
 */
public final class ScreenDebugKeys {
    private ScreenDebugKeys() {}

    public static boolean isCombinationKey(final int key) {
        switch (key) {
            case GLFW.GLFW_KEY_A:
            case GLFW.GLFW_KEY_B:
            case GLFW.GLFW_KEY_C:
            case GLFW.GLFW_KEY_D:
            case GLFW.GLFW_KEY_G:
            case GLFW.GLFW_KEY_H:
            case GLFW.GLFW_KEY_I:
            case GLFW.GLFW_KEY_N:
            case GLFW.GLFW_KEY_P:
            case GLFW.GLFW_KEY_T:
            case GLFW.GLFW_KEY_1:
            case GLFW.GLFW_KEY_2:
            case GLFW.GLFW_KEY_F6:
                return true;
            default:
                return false;
        }
    }
}
