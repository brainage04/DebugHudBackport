package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.math.Quaternion;
import com.mojang.math.Vector3f;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.Mth;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

public final class Gizmos {

    private static final int RED_CORNER_TINT = 0xFFFF7777;
    private static final int GREEN_CORNER_TINT = 0xFF77FF77;
    private static final int BLUE_CORNER_TINT = 0xFF7777FF;
    private static final float OPPOSITE_DIRECTION_EPSILON = 1.0E-6F;
    private static final float DEFAULT_LINE_WIDTH = 3.0F;
    private static final float DEFAULT_ARROW_WIDTH = 2.5F;
    private static final int LAST_CORNER_INDEX = 3;
    private static final List<Gizmos> COLLECTED = new ArrayList<>();

    private final Primitives.IEmitter emitter;
    private boolean alwaysOnTop;

    private Gizmos(final Primitives.IEmitter emitter) {
        this.emitter = emitter;
    }

    static void drain(final Primitives standard, final Primitives onTop) {
        for (Gizmos gizmo : COLLECTED) {
            gizmo.emitter.emit(gizmo.alwaysOnTop ? onTop : standard);
        }
        COLLECTED.clear();
    }

    private static Gizmos add(final Primitives.IEmitter emitter) {
        final Gizmos gizmo = new Gizmos(emitter);
        COLLECTED.add(gizmo);
        return gizmo;
    }

    public Gizmos setAlwaysOnTop() {
        this.alwaysOnTop = true;
        return this;
    }

    public static Gizmos line(final Vec3 start, final Vec3 end, final int argb) {
        return line(start, end, argb, DEFAULT_LINE_WIDTH);
    }

    public static Gizmos line(final Vec3 start, final Vec3 end, final int argb, final float width) {
        return add(primitives -> primitives.addLine(start, end, argb, width));
    }

    public static Gizmos cuboid(final BlockPos pos, final GizmoStyle style) {
        return cuboid(new AABB(pos), style);
    }

    public static Gizmos cuboid(final AABB aabb, final GizmoStyle style) {
        return cuboid(aabb, style, false);
    }

    public static Gizmos cuboid(
            final AABB aabb, final GizmoStyle style, final boolean coloredCorner) {
        return add(primitives -> emitCuboid(primitives, aabb, style, coloredCorner));
    }

    public static Gizmos rect(
            final Vec3 cornerA, final Vec3 cornerB, final Direction face, final GizmoStyle style) {
        final Vec3[] corners = faceCorners(cornerA, cornerB, face);
        return rect(corners[0], corners[1], corners[2], corners[LAST_CORNER_INDEX], style);
    }

    public static Gizmos rect(
            final Vec3 a, final Vec3 b, final Vec3 c, final Vec3 d, final GizmoStyle style) {
        return add(
                primitives -> {
                    if (style.hasFill()) {
                        primitives.addQuad(a, b, c, d, style.fill);
                    }
                    if (style.hasStroke()) {
                        primitives.addLine(a, b, style.stroke, style.strokeWidth);
                        primitives.addLine(b, c, style.stroke, style.strokeWidth);
                        primitives.addLine(c, d, style.stroke, style.strokeWidth);
                        primitives.addLine(d, a, style.stroke, style.strokeWidth);
                    }
                });
    }

    public static Gizmos point(final Vec3 pos, final int argb, final float size) {
        return add(primitives -> primitives.addPoint(pos, argb, size));
    }

    public static Gizmos arrow(final Vec3 start, final Vec3 end, final int argb) {
        return arrow(start, end, argb, DEFAULT_ARROW_WIDTH);
    }

    public static Gizmos arrow(
            final Vec3 start, final Vec3 end, final int argb, final float width) {
        return add(
                primitives -> {
                    primitives.addLine(start, end, argb, width);
                    final Vec3 direction = end.subtract(start).normalize();
                    final Quaternion rotation =
                            rotationTo(
                                    new Vector3f(1.0F, 0.0F, 0.0F),
                                    new Vector3f(
                                            (float) direction.x,
                                            (float) direction.y,
                                            (float) direction.z));
                    final float length = (float) Mth.clamp(end.distanceTo(start) * 0.1F, 0.1F, 1.0);
                    final float[][] tips = {
                        {-length, length, 0.0F},
                        {-length, 0.0F, length},
                        {-length, -length, 0.0F},
                        {-length, 0.0F, -length}
                    };
                    for (float[] tip : tips) {
                        final Vector3f rotated = new Vector3f(tip[0], tip[1], tip[2]);
                        rotated.transform(rotation);
                        primitives.addLine(
                                end.add(rotated.x(), rotated.y(), rotated.z()), end, argb, width);
                    }
                });
    }

    public static Gizmos billboardText(final String text, final Vec3 pos, final TextStyle style) {
        return add(primitives -> primitives.addText(pos, text, style));
    }

    private static void emitCuboid(
            final Primitives primitives,
            final AABB aabb,
            final GizmoStyle style,
            final boolean coloredCorner) {
        final double x0 = aabb.minX;
        final double y0 = aabb.minY;
        final double z0 = aabb.minZ;
        final double x1 = aabb.maxX;
        final double y1 = aabb.maxY;
        final double z1 = aabb.maxZ;
        if (style.hasFill()) {
            final int color = style.fill;
            primitives.addQuad(
                    new Vec3(x1, y0, z0),
                    new Vec3(x1, y1, z0),
                    new Vec3(x1, y1, z1),
                    new Vec3(x1, y0, z1),
                    color);
            primitives.addQuad(
                    new Vec3(x0, y0, z0),
                    new Vec3(x0, y0, z1),
                    new Vec3(x0, y1, z1),
                    new Vec3(x0, y1, z0),
                    color);
            primitives.addQuad(
                    new Vec3(x0, y0, z0),
                    new Vec3(x0, y1, z0),
                    new Vec3(x1, y1, z0),
                    new Vec3(x1, y0, z0),
                    color);
            primitives.addQuad(
                    new Vec3(x0, y0, z1),
                    new Vec3(x1, y0, z1),
                    new Vec3(x1, y1, z1),
                    new Vec3(x0, y1, z1),
                    color);
            primitives.addQuad(
                    new Vec3(x0, y1, z0),
                    new Vec3(x0, y1, z1),
                    new Vec3(x1, y1, z1),
                    new Vec3(x1, y1, z0),
                    color);
            primitives.addQuad(
                    new Vec3(x0, y0, z0),
                    new Vec3(x1, y0, z0),
                    new Vec3(x1, y0, z1),
                    new Vec3(x0, y0, z1),
                    color);
        }
        if (style.hasStroke()) {
            final int color = style.stroke;
            final float width = style.strokeWidth;
            primitives.addLine(
                    new Vec3(x0, y0, z0),
                    new Vec3(x1, y0, z0),
                    coloredCorner ? Argb.multiply(color, RED_CORNER_TINT) : color,
                    width);
            primitives.addLine(
                    new Vec3(x0, y0, z0),
                    new Vec3(x0, y1, z0),
                    coloredCorner ? Argb.multiply(color, GREEN_CORNER_TINT) : color,
                    width);
            primitives.addLine(
                    new Vec3(x0, y0, z0),
                    new Vec3(x0, y0, z1),
                    coloredCorner ? Argb.multiply(color, BLUE_CORNER_TINT) : color,
                    width);
            primitives.addLine(new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), color, width);
            primitives.addLine(new Vec3(x1, y1, z0), new Vec3(x0, y1, z0), color, width);
            primitives.addLine(new Vec3(x0, y1, z0), new Vec3(x0, y1, z1), color, width);
            primitives.addLine(new Vec3(x0, y1, z1), new Vec3(x0, y0, z1), color, width);
            primitives.addLine(new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), color, width);
            primitives.addLine(new Vec3(x1, y0, z1), new Vec3(x1, y0, z0), color, width);
            primitives.addLine(new Vec3(x0, y1, z1), new Vec3(x1, y1, z1), color, width);
            primitives.addLine(new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), color, width);
            primitives.addLine(new Vec3(x1, y1, z0), new Vec3(x1, y1, z1), color, width);
        }
    }

    private static Vec3[] faceCorners(final Vec3 a, final Vec3 b, final Direction face) {
        switch (face) {
            case DOWN:
                return new Vec3[] {
                    new Vec3(a.x, a.y, a.z),
                    new Vec3(b.x, a.y, a.z),
                    new Vec3(b.x, a.y, b.z),
                    new Vec3(a.x, a.y, b.z)
                };
            case UP:
                return new Vec3[] {
                    new Vec3(a.x, b.y, a.z),
                    new Vec3(a.x, b.y, b.z),
                    new Vec3(b.x, b.y, b.z),
                    new Vec3(b.x, b.y, a.z)
                };
            case NORTH:
                return new Vec3[] {
                    new Vec3(a.x, a.y, a.z),
                    new Vec3(a.x, b.y, a.z),
                    new Vec3(b.x, b.y, a.z),
                    new Vec3(b.x, a.y, a.z)
                };
            case SOUTH:
                return new Vec3[] {
                    new Vec3(a.x, a.y, b.z),
                    new Vec3(b.x, a.y, b.z),
                    new Vec3(b.x, b.y, b.z),
                    new Vec3(a.x, b.y, b.z)
                };
            case WEST:
                return new Vec3[] {
                    new Vec3(a.x, a.y, a.z),
                    new Vec3(a.x, a.y, b.z),
                    new Vec3(a.x, b.y, b.z),
                    new Vec3(a.x, b.y, a.z)
                };
            case EAST:
            default:
                return new Vec3[] {
                    new Vec3(b.x, a.y, a.z),
                    new Vec3(b.x, b.y, a.z),
                    new Vec3(b.x, b.y, b.z),
                    new Vec3(b.x, a.y, b.z)
                };
        }
    }

    private static Quaternion rotationTo(final Vector3f from, final Vector3f to) {
        final float dot = from.dot(to);
        if (dot < -1.0F + OPPOSITE_DIRECTION_EPSILON) {
            // Opposite directions: rotate half a turn around any perpendicular axis.
            return new Quaternion(0.0F, 1.0F, 0.0F, 0.0F);
        }
        final Vector3f cross = from.copy();
        cross.cross(to);
        final float w = 1.0F + dot;
        final float norm =
                Mth.sqrt(
                        cross.x() * cross.x()
                                + cross.y() * cross.y()
                                + cross.z() * cross.z()
                                + w * w);
        return new Quaternion(cross.x() / norm, cross.y() / norm, cross.z() / norm, w / norm);
    }
}
