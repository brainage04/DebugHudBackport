package io.github.brainage04.debughudbackport.debug.render;

/** 26.4's {@code GizmoStyle}: an outline colour and width, and a fill colour (0 for none). */
public final class GizmoStyle {
    private static final float DEFAULT_WIDTH = 2.5F;

    final int stroke;
    final float strokeWidth;
    final int fill;

    private GizmoStyle(int stroke, float strokeWidth, int fill) {
        this.stroke = stroke;
        this.strokeWidth = strokeWidth;
        this.fill = fill;
    }

    public static GizmoStyle stroke(int argb) {
        return new GizmoStyle(argb, DEFAULT_WIDTH, 0);
    }

    public static GizmoStyle stroke(int argb, float width) {
        return new GizmoStyle(argb, width, 0);
    }

    public static GizmoStyle fill(int argb) {
        return new GizmoStyle(0, 0.0F, argb);
    }

    boolean hasFill() {
        return fill != 0;
    }

    boolean hasStroke() {
        return stroke != 0 && strokeWidth > 0.0F;
    }
}
