package io.github.brainage04.debughudbackport.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

/**
 * 26.4's {@code debugGuiScale} option, kept in {@code options.txt} under the same key: the debug
 * overlay's own GUI scale, from -1 (unchanged) and 0 (auto) up to the largest scale that fits.
 */
public final class DebugGuiScaleOption {
    private static int value = DebugOverlayScale.AUTO;

    private DebugGuiScaleOption() {}

    public static int get() {
        return value;
    }

    public static void set(int newValue) {
        value = newValue;
    }

    public static void load(String serialized) {
        try {
            value = Math.max(DebugOverlayScale.UNCHANGED, Integer.parseInt(serialized));
        } catch (NumberFormatException ignored) {
            value = DebugOverlayScale.AUTO;
        }
    }

    /** The largest value the button offers, as 26.4's {@code ClampingLazyMaxIntRange}. */
    private static int max() {
        Minecraft minecraft = Minecraft.getInstance();
        return minecraft.getWindow().calculateScale(0, minecraft.isEnforceUnicode());
    }

    /** The next value, forwards or (with shift) backwards, wrapping like 26.4's cycle button. */
    public static int cycle(boolean backwards) {
        int min = DebugOverlayScale.UNCHANGED;
        int max = max();
        int current = Math.max(min, Math.min(value, max));
        if (backwards) {
            return current <= min ? max : current - 1;
        }
        return current >= max ? min : current + 1;
    }

    public static Component caption(int scale) {
        if (scale == DebugOverlayScale.UNCHANGED) {
            return new TranslatableComponent("options.debugGuiScale.unchanged");
        } else if (scale == DebugOverlayScale.AUTO) {
            return new TranslatableComponent("options.guiScale.auto");
        }
        return new TextComponent(Integer.toString(scale));
    }
}
