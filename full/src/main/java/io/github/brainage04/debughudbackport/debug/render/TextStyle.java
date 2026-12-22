package io.github.brainage04.debughudbackport.debug.render;

/** Text centred on its position. */
public final class TextStyle {
    public static final float DEFAULT_SCALE = 0.32F;

    final int color;
    final float scale;

    private TextStyle(final int color, final float scale) {
        this.color = color;
        this.scale = scale;
    }

    public static TextStyle whiteAndCentered() {
        return forColorAndCentered(-1);
    }

    public static TextStyle forColorAndCentered(final int argb) {
        return new TextStyle(argb, DEFAULT_SCALE);
    }

    public TextStyle withScale(final float newScale) {
        return new TextStyle(this.color, newScale);
    }
}
