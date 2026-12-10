package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;

public final class DebugOverlayScale {
    public static final int UNCHANGED = -1;
    public static final int AUTO = 0;

    private static IntSupplier setting = () -> UNCHANGED;
    private static int depth;
    private static boolean scaled;
    private static int width;
    private static int height;
    private static int scale;

    private DebugOverlayScale() {}

    public static void setSetting(final IntSupplier newSetting) {
        setting = newSetting;
    }

    public static void push() {
        if (depth++ > 0) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        final Window window = minecraft.getWindow();
        final int standardGuiScale = (int) window.getGuiScale();
        int newScale = setting.getAsInt();
        if (newScale == UNCHANGED) {
            newScale = standardGuiScale;
        } else if (newScale == AUTO) {
            newScale = window.calculateScale(0, minecraft.isEnforceUnicode()) / 2;
        } else {
            newScale = window.calculateScale(newScale, minecraft.isEnforceUnicode());
        }
        scaled = newScale < standardGuiScale && newScale > 0;
        if (scaled) {
            final float factor = (float) newScale / standardGuiScale;
            RenderSystem.pushMatrix();
            RenderSystem.scalef(factor, factor, 1.0F);
            scale = newScale;
            width = window.getWidth() / newScale;
            height = window.getHeight() / newScale;
        }
    }

    public static void pop() {
        if (--depth > 0) {
            return;
        }
        if (scaled) {
            RenderSystem.popMatrix();
            scaled = false;
        }
    }

    public static double scale() {
        return scaled ? scale : Minecraft.getInstance().getWindow().getGuiScale();
    }

    public static int width() {
        return scaled ? width : Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    public static int height() {
        return scaled ? height : Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }
}
