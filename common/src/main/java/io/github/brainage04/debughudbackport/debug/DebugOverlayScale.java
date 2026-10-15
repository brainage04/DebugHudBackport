package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import java.util.function.IntSupplier;
import net.minecraft.client.Minecraft;

/**
 * 26.4's debug overlay GUI scale: the overlay (text, charts and pie) can be drawn at a smaller GUI
 * scale than the rest of the game. The setting is -1 for unchanged, 0 for auto (half the largest
 * scale that fits the window) or a scale; it only ever shrinks the overlay.
 */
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

    /** Sets where the edition keeps the setting; editions that never set it keep the GUI scale. */
    public static void setSetting(IntSupplier newSetting) {
        setting = newSetting;
    }

    /** Starts drawing at the overlay scale; nested calls share the outermost one. */
    public static void push() {
        push(Integer.MAX_VALUE);
    }

    /** Like {@link #push()}, but never at a GUI scale above {@code maxScale}. */
    public static void push(int maxScale) {
        if (depth++ > 0) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Window window = minecraft.getWindow();
        int standardGuiScale = (int) window.getGuiScale();
        int newScale = setting.getAsInt();
        if (newScale == UNCHANGED) {
            newScale = standardGuiScale;
        } else if (newScale == AUTO) {
            newScale = window.calculateScale(0, minecraft.isEnforceUnicode()) / 2;
        } else {
            newScale = window.calculateScale(newScale, minecraft.isEnforceUnicode());
        }
        newScale = Math.min(newScale, maxScale);
        scaled = newScale < standardGuiScale && newScale > 0;
        if (scaled) {
            float factor = (float) newScale / standardGuiScale;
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

    /** Window pixels per overlay GUI pixel. */
    public static double scale() {
        return scaled ? scale : Minecraft.getInstance().getWindow().getGuiScale();
    }

    /** The overlay's width in its own GUI pixels. */
    public static int width() {
        return scaled ? width : Minecraft.getInstance().getWindow().getGuiScaledWidth();
    }

    /** The overlay's height in its own GUI pixels. */
    public static int height() {
        return scaled ? height : Minecraft.getInstance().getWindow().getGuiScaledHeight();
    }
}
