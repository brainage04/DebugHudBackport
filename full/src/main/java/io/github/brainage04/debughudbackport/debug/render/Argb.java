package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.util.Mth;

public final class Argb {
    private Argb() {}

    public static int alpha(final int color) {
        return color >>> 24;
    }

    public static int red(final int color) {
        return color >> 16 & 0xFF;
    }

    public static int green(final int color) {
        return color >> 8 & 0xFF;
    }

    public static int blue(final int color) {
        return color & 0xFF;
    }

    public static int color(final int alpha, final int red, final int green, final int blue) {
        return (alpha & 0xFF) << 24 | (red & 0xFF) << 16 | (green & 0xFF) << 8 | blue & 0xFF;
    }

    public static int color(final float alpha, final int rgb) {
        return as8BitChannel(alpha) << 24 | rgb & 0xFFFFFF;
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
        return color | 0xFF000000;
    }

    public static int multiply(final int lhs, final int rhs) {
        return color(
                alpha(lhs) * alpha(rhs) / 255,
                red(lhs) * red(rhs) / 255,
                green(lhs) * green(rhs) / 255,
                blue(lhs) * blue(rhs) / 255);
    }

    public static int srgbLerp(final float alpha, final int p0, final int p1) {
        return color(
                Mth.floor(Mth.lerp(alpha, alpha(p0), alpha(p1))),
                Mth.floor(Mth.lerp(alpha, red(p0), red(p1))),
                Mth.floor(Mth.lerp(alpha, green(p0), green(p1))),
                Mth.floor(Mth.lerp(alpha, blue(p0), blue(p1))));
    }

    private static int as8BitChannel(final float value) {
        return Mth.floor(value * 255.0F);
    }
}
