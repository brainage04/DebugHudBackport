package io.github.brainage04.debughudbackport.debug;

import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;

public final class DebugGuiScaleOption {
    private static int value = DebugOverlayScale.AUTO;

    private DebugGuiScaleOption() {}

    public static int get() {
        return value;
    }

    public static void set(final int newValue) {
        value = newValue;
    }

    public static void load(final String serialized) {
        if (serialized == null) {
            value = DebugOverlayScale.AUTO;
            return;
        }
        try {
            value = Math.max(DebugOverlayScale.UNCHANGED, Integer.parseInt(serialized.trim()));
        } catch (NumberFormatException ignored) {
            value = DebugOverlayScale.AUTO;
        }
    }

    private static int max() {
        final Minecraft minecraft = Minecraft.getInstance();
        return minecraft.getWindow().calculateScale(0, minecraft.isEnforceUnicode());
    }

    public static int cycle(final boolean backwards) {
        final int min = DebugOverlayScale.UNCHANGED;
        final int max = max();
        final int current = Math.max(min, Math.min(value, max));
        if (backwards) {
            return current <= min ? max : current - 1;
        }
        return current >= max ? min : current + 1;
    }

    public static Component caption(final int scale) {
        if (scale == DebugOverlayScale.UNCHANGED) {
            return new TranslatableComponent("options.debugGuiScale.unchanged");
        } else if (scale == DebugOverlayScale.AUTO) {
            return new TranslatableComponent("options.guiScale.auto");
        }
        return new TextComponent(Integer.toString(scale));
    }
}
