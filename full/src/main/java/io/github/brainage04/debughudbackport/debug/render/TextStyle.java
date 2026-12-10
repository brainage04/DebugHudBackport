package io.github.brainage04.debughudbackport.debug.render;

import java.util.OptionalDouble;

public final class TextStyle {
    public static final float DEFAULT_SCALE = 0.32F;

    final int color;
    final float scale;
    final OptionalDouble adjustLeft;

    private TextStyle(final int color, final float scale, final OptionalDouble adjustLeft) {
        this.color = color;
        this.scale = scale;
        this.adjustLeft = adjustLeft;
    }

    public static TextStyle whiteAndCentered() {
        return new TextStyle(-1, DEFAULT_SCALE, OptionalDouble.empty());
    }

    public static TextStyle forColorAndCentered(final int argb) {
        return new TextStyle(argb, DEFAULT_SCALE, OptionalDouble.empty());
    }

    public static TextStyle forColor(final int argb) {
        return new TextStyle(argb, DEFAULT_SCALE, OptionalDouble.of(0.0));
    }

    public TextStyle withScale(final float newScale) {
        return new TextStyle(this.color, newScale, this.adjustLeft);
    }

    public TextStyle withLeftAlignment(final float newAdjustLeft) {
        return new TextStyle(this.color, this.scale, OptionalDouble.of(newAdjustLeft));
    }
}
