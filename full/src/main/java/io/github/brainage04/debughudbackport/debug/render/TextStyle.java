package io.github.brainage04.debughudbackport.debug.render;

import java.util.OptionalDouble;

/** 26.4's {@code TextGizmo.Style}: colour, size (0.32 blocks per 16 font pixels) and alignment. */
public final class TextStyle {
    public static final float DEFAULT_SCALE = 0.32F;

    final int color;
    final float scale;
    final OptionalDouble adjustLeft;

    private TextStyle(int color, float scale, OptionalDouble adjustLeft) {
        this.color = color;
        this.scale = scale;
        this.adjustLeft = adjustLeft;
    }

    public static TextStyle whiteAndCentered() {
        return new TextStyle(-1, DEFAULT_SCALE, OptionalDouble.empty());
    }

    public static TextStyle forColorAndCentered(int argb) {
        return new TextStyle(argb, DEFAULT_SCALE, OptionalDouble.empty());
    }

    public static TextStyle forColor(int argb) {
        return new TextStyle(argb, DEFAULT_SCALE, OptionalDouble.of(0.0));
    }

    public TextStyle withScale(float newScale) {
        return new TextStyle(color, newScale, adjustLeft);
    }

    public TextStyle withLeftAlignment(float newAdjustLeft) {
        return new TextStyle(color, scale, OptionalDouble.of(newAdjustLeft));
    }
}
