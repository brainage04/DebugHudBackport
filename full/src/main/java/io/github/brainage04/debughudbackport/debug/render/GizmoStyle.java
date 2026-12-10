package io.github.brainage04.debughudbackport.debug.render;

public final class GizmoStyle {
    private static final float DEFAULT_WIDTH = 2.5F;

    final int stroke;
    final float strokeWidth;
    final int fill;

    private GizmoStyle(final int stroke, final float strokeWidth, final int fill) {
        this.stroke = stroke;
        this.strokeWidth = strokeWidth;
        this.fill = fill;
    }

    public static GizmoStyle stroke(final int argb) {
        return new GizmoStyle(argb, DEFAULT_WIDTH, 0);
    }

    public static GizmoStyle stroke(final int argb, final float width) {
        return new GizmoStyle(argb, width, 0);
    }

    public static GizmoStyle fill(final int argb) {
        return new GizmoStyle(0, 0.0F, argb);
    }

    boolean hasFill() {
        return this.fill != 0;
    }

    boolean hasStroke() {
        return this.stroke != 0 && this.strokeWidth > 0.0F;
    }
}
