package io.github.brainage04.debughudbackport.input;

import org.lwjgl.glfw.GLFW;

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
