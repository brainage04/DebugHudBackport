package io.github.brainage04.debughudbackport.debug.render;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.phys.Vec3;

final class Primitives {

    private static final int OPAQUE_ALPHA = 255;

    interface IEmitter {
        void emit(Primitives primitives);
    }

    static final class EnumLine {
        final Vec3 start;
        final Vec3 end;
        final int color;
        final float width;

        EnumLine(final Vec3 start, final Vec3 end, final int color, final float width) {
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

        Quad(final Vec3 a, final Vec3 b, final Vec3 c, final Vec3 d, final int color) {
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

        Text(final Vec3 pos, final String text, final TextStyle style) {
            this.pos = pos;
            this.text = text;
            this.style = style;
        }
    }

    static final class Point {
        final Vec3 pos;
        final int color;
        final float size;

        Point(final Vec3 pos, final int color, final float size) {
            this.pos = pos;
            this.color = color;
            this.size = size;
        }
    }

    static final class Group {
        final boolean opaque;
        final List<EnumLine> lines = new ArrayList<>();
        final List<Quad> quads = new ArrayList<>();
        final List<Text> texts = new ArrayList<>();
        final List<Point> points = new ArrayList<>();

        Group(final boolean opaque) {
            this.opaque = opaque;
        }

        boolean isEmpty() {
            return this.lines.isEmpty()
                    && this.quads.isEmpty()
                    && this.texts.isEmpty()
                    && this.points.isEmpty();
        }
    }

    final Group opaque = new Group(true);
    final Group translucent = new Group(false);

    private Group group(final int color) {
        return Argb.alpha(color) < OPAQUE_ALPHA ? this.translucent : this.opaque;
    }

    void addLine(final Vec3 start, final Vec3 end, final int color, final float width) {
        this.group(color).lines.add(new EnumLine(start, end, color, width));
    }

    void addQuad(final Vec3 a, final Vec3 b, final Vec3 c, final Vec3 d, final int color) {
        this.group(color).quads.add(new Quad(a, b, c, d, color));
    }

    void addText(final Vec3 pos, final String text, final TextStyle style) {
        this.group(style.color).texts.add(new Text(pos, text, style));
    }

    void addPoint(final Vec3 pos, final int color, final float size) {
        this.group(color).points.add(new Point(pos, color, size));
    }

    boolean isEmpty() {
        return this.opaque.isEmpty() && this.translucent.isEmpty();
    }
}
