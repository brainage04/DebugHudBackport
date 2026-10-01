package io.github.brainage04.debughudbackport.debug;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TextComponent;

/** Builds a fact's value: {@link #value} parts are white, {@link #text} parts use the filler colour. */
public final class DebugFact {
    private static final Style VALUE_STYLE = Style.EMPTY.withColor(TextColor.fromRgb(0xFFFFFF));

    private final MutableComponent component = new TextComponent("");

    public DebugFact text(Component text) {
        component.append(text);
        return this;
    }

    public DebugFact text(String text) {
        component.append(text);
        return this;
    }

    public DebugFact value(String value) {
        component.append(new TextComponent(value).withStyle(VALUE_STYLE));
        return this;
    }

    public DebugFact value(long value) {
        return value(String.valueOf(value));
    }

    public DebugFact value(int value) {
        return value(String.valueOf(value));
    }

    public DebugFact formattedValue(String format, Object... args) {
        return value(String.format(Locale.ROOT, format, args));
    }

    public Component result() {
        return component;
    }
}
