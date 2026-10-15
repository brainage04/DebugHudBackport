package io.github.brainage04.debughudbackport.debug.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

/** 26.4's {@code DrawableGizmoPrimitives}: shapes split into an opaque and a translucent group. */
final class Primitives {
    interface Emitter {
        void emit(Primitives primitives);
    }

    static final class Line {
        final Vec3 start;
        final Vec3 end;
        final int color;
        final float width;

        Line(Vec3 start, Vec3 end, int color, float width) {
            this.start = start;
            this.end = end;
            this.color = color;
            this.width = width;
        }
    }

    static final class Quad {
        final Vec3 a;
        final Vec3 b;
        final Vec3 c;
        final Vec3 d;
        final int color;

        Quad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
            this.a = a;
            this.b = b;
            this.c = c;
            this.d = d;
            this.color = color;
        }
    }

    static final class Text {
        final Vec3 pos;
        final String text;
        final TextStyle style;

        Text(Vec3 pos, String text, TextStyle style) {
            this.pos = pos;
            this.text = text;
            this.style = style;
        }
    }

    static final class Point {
        final Vec3 pos;
        final int color;
        final float size;

        Point(Vec3 pos, int color, float size) {
            this.pos = pos;
            this.color = color;
            this.size = size;
        }
    }

    static final class Group {
        final boolean opaque;
        final List<Line> lines = new ArrayList<>();
        final List<Quad> quads = new ArrayList<>();
        final List<Text> texts = new ArrayList<>();
        final List<Point> points = new ArrayList<>();

        Group(boolean opaque) {
            this.opaque = opaque;
        }

        boolean isEmpty() {
            return lines.isEmpty() && quads.isEmpty() && texts.isEmpty() && points.isEmpty();
        }
    }

    final Group opaque = new Group(true);
    final Group translucent = new Group(false);

    private Group group(int color) {
        return Argb.alpha(color) < 255 ? translucent : opaque;
    }

    void addLine(Vec3 start, Vec3 end, int color, float width) {
        group(color).lines.add(new Line(start, end, color, width));
    }

    void addQuad(Vec3 a, Vec3 b, Vec3 c, Vec3 d, int color) {
        group(color).quads.add(new Quad(a, b, c, d, color));
    }

    void addText(Vec3 pos, String text, TextStyle style) {
        group(style.color).texts.add(new Text(pos, text, style));
    }

    void addPoint(Vec3 pos, int color, float size) {
        group(color).points.add(new Point(pos, color, size));
    }

    boolean isEmpty() {
        return opaque.isEmpty() && translucent.isEmpty();
    }
}
