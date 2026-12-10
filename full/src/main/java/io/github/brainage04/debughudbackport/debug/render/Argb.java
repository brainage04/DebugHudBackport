package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.util.Mth;

public final class Argb {

    private static final int OPAQUE_ALPHA_MASK = 0xFF000000;
    private static final int RGB_MASK = 0xFFFFFF;
    private static final float MAX_CHANNEL_FLOAT = 255.0F;
    private static final int CHANNEL_MASK = 0xFF;
    private static final int MAX_CHANNEL = 255;
    private static final int ALPHA_SHIFT = 24;
    private static final int RED_SHIFT = 16;
    private static final int GREEN_SHIFT = 8;

    private Argb() {}

    public static int alpha(final int color) {
        return color >>> ALPHA_SHIFT;
    }

    public static int red(final int color) {
        return color >> RED_SHIFT & CHANNEL_MASK;
    }

    public static int green(final int color) {
        return color >> GREEN_SHIFT & CHANNEL_MASK;
    }

    public static int blue(final int color) {
        return color & CHANNEL_MASK;
    }

    public static int color(final int alpha, final int red, final int green, final int blue) {
        return (alpha & CHANNEL_MASK) << ALPHA_SHIFT
                | (red & CHANNEL_MASK) << RED_SHIFT
                | (green & CHANNEL_MASK) << GREEN_SHIFT
                | blue & CHANNEL_MASK;
    }

    public static int color(final float alpha, final int rgb) {
        return as8BitChannel(alpha) << ALPHA_SHIFT | rgb & RGB_MASK;
    }

    public static int colorFromFloat(
            final float alpha, final float red, final float green, final float blue) {
        return color(
                as8BitChannel(alpha),
                as8BitChannel(red),
                as8BitChannel(green),
                as8BitChannel(blue));
    }

    public static int opaque(final int color) {
        return color | OPAQUE_ALPHA_MASK;
    }

    public static int multiply(final int lhs, final int rhs) {
        return color(
                alpha(lhs) * alpha(rhs) / MAX_CHANNEL,
                red(lhs) * red(rhs) / MAX_CHANNEL,
                green(lhs) * green(rhs) / MAX_CHANNEL,
                blue(lhs) * blue(rhs) / MAX_CHANNEL);
    }

    public static int srgbLerp(final float alpha, final int p0, final int p1) {
        return color(
                Mth.floor(Mth.lerp(alpha, alpha(p0), alpha(p1))),
                Mth.floor(Mth.lerp(alpha, red(p0), red(p1))),
                Mth.floor(Mth.lerp(alpha, green(p0), green(p1))),
                Mth.floor(Mth.lerp(alpha, blue(p0), blue(p1))));
    }

    private static int as8BitChannel(final float value) {
        return Mth.floor(value * MAX_CHANNEL_FLOAT);
    }
}
