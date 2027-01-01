package io.github.brainage04.debughudbackport.debug;

import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TextComponent;

public final class DebugFact {
    private static final Style VALUE_STYLE = Style.EMPTY.withColor(TextColor.fromRgb(0xFFFFFF));

    private final MutableComponent component = new TextComponent("");

    public DebugFact text(final Component text) {
        this.component.append(text);
        return this;
    }

    public DebugFact text(final String text) {
        this.component.append(text);
        return this;
    }

    public DebugFact value(final String value) {
        this.component.append(new TextComponent(value).withStyle(VALUE_STYLE));
        return this;
    }

    public DebugFact value(final long value) {
        return this.value(String.valueOf(value));
    }

    public DebugFact value(final int value) {
        return this.value(String.valueOf(value));
    }

    public DebugFact formattedValue(final String format, final Object... args) {
        return this.value(String.format(Locale.ROOT, format, args));
    }

    public Component result() {
        return this.component;
    }
}
