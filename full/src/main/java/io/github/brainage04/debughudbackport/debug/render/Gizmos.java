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

/**
 * 26.4's {@code Gizmos}: the shapes debug renderers emit each frame. They are collected while the
 * renderers run and drawn afterwards by {@link GizmoRenderer}.
 */
public final class Gizmos {
    private static final List<Gizmos> COLLECTED = new ArrayList<>();

    private final Primitives.Emitter emitter;
    private boolean alwaysOnTop;

    private Gizmos(Primitives.Emitter emitter) {
        this.emitter = emitter;
    }

    /** Drains the gizmos collected this frame into {@code standard} and {@code alwaysOnTop}. */
    static void drain(Primitives standard, Primitives onTop) {
        for (Gizmos gizmo : COLLECTED) {
            gizmo.emitter.emit(gizmo.alwaysOnTop ? onTop : standard);
        }
        COLLECTED.clear();
    }

    private static Gizmos add(Primitives.Emitter emitter) {
        Gizmos gizmo = new Gizmos(emitter);
        COLLECTED.add(gizmo);
        return gizmo;
    }

    /** Draws this gizmo over everything else, as 26.4's {@code setAlwaysOnTop}. */
    public Gizmos setAlwaysOnTop() {
        alwaysOnTop = true;
        return this;
    }

    public static Gizmos line(Vec3 start, Vec3 end, int argb) {
        return line(start, end, argb, 3.0F);
    }

    public static Gizmos line(Vec3 start, Vec3 end, int argb, float width) {
        return add(primitives -> primitives.addLine(start, end, argb, width));
    }

    public static Gizmos cuboid(BlockPos pos, GizmoStyle style) {
        return cuboid(new AABB(pos), style);
    }

    public static Gizmos cuboid(AABB aabb, GizmoStyle style) {
        return cuboid(aabb, style, false);
    }

    public static Gizmos cuboid(AABB aabb, GizmoStyle style, boolean coloredCorner) {
        return add(primitives -> emitCuboid(primitives, aabb, style, coloredCorner));
    }

    public static Gizmos rect(Vec3 cornerA, Vec3 cornerB, Direction face, GizmoStyle style) {
        Vec3[] corners = faceCorners(cornerA, cornerB, face);
        return rect(corners[0], corners[1], corners[2], corners[3], style);
    }

    public static Gizmos rect(Vec3 a, Vec3 b, Vec3 c, Vec3 d, GizmoStyle style) {
        return add(primitives -> {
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

    public static Gizmos point(Vec3 pos, int argb, float size) {
        return add(primitives -> primitives.addPoint(pos, argb, size));
    }

    public static Gizmos arrow(Vec3 start, Vec3 end, int argb) {
        return arrow(start, end, argb, 2.5F);
    }

    public static Gizmos arrow(Vec3 start, Vec3 end, int argb, float width) {
        return add(primitives -> {
            primitives.addLine(start, end, argb, width);
            Vec3 direction = end.subtract(start).normalize();
            Quaternion rotation = rotationTo(new Vector3f(1.0F, 0.0F, 0.0F),
                    new Vector3f((float) direction.x, (float) direction.y, (float) direction.z));
            float length = (float) Mth.clamp(end.distanceTo(start) * 0.1F, 0.1F, 1.0);
            float[][] tips = {{-length, length, 0.0F}, {-length, 0.0F, length}, {-length, -length, 0.0F}, {-length, 0.0F, -length}};
            for (float[] tip : tips) {
                Vector3f rotated = new Vector3f(tip[0], tip[1], tip[2]);
                rotated.transform(rotation);
                primitives.addLine(end.add(rotated.x(), rotated.y(), rotated.z()), end, argb, width);
            }
        });
    }

    public static Gizmos billboardText(String text, Vec3 pos, TextStyle style) {
        return add(primitives -> primitives.addText(pos, text, style));
    }

    private static void emitCuboid(Primitives primitives, AABB aabb, GizmoStyle style, boolean coloredCorner) {
        double x0 = aabb.minX;
        double y0 = aabb.minY;
        double z0 = aabb.minZ;
        double x1 = aabb.maxX;
        double y1 = aabb.maxY;
        double z1 = aabb.maxZ;
        if (style.hasFill()) {
            int color = style.fill;
            primitives.addQuad(new Vec3(x1, y0, z0), new Vec3(x1, y1, z0), new Vec3(x1, y1, z1), new Vec3(x1, y0, z1), color);
            primitives.addQuad(new Vec3(x0, y0, z0), new Vec3(x0, y0, z1), new Vec3(x0, y1, z1), new Vec3(x0, y1, z0), color);
            primitives.addQuad(new Vec3(x0, y0, z0), new Vec3(x0, y1, z0), new Vec3(x1, y1, z0), new Vec3(x1, y0, z0), color);
            primitives.addQuad(new Vec3(x0, y0, z1), new Vec3(x1, y0, z1), new Vec3(x1, y1, z1), new Vec3(x0, y1, z1), color);
            primitives.addQuad(new Vec3(x0, y1, z0), new Vec3(x0, y1, z1), new Vec3(x1, y1, z1), new Vec3(x1, y1, z0), color);
            primitives.addQuad(new Vec3(x0, y0, z0), new Vec3(x1, y0, z0), new Vec3(x1, y0, z1), new Vec3(x0, y0, z1), color);
        }
        if (style.hasStroke()) {
            int color = style.stroke;
            float width = style.strokeWidth;
            primitives.addLine(new Vec3(x0, y0, z0), new Vec3(x1, y0, z0), coloredCorner ? Argb.multiply(color, 0xFFFF7777) : color, width);
            primitives.addLine(new Vec3(x0, y0, z0), new Vec3(x0, y1, z0), coloredCorner ? Argb.multiply(color, 0xFF77FF77) : color, width);
            primitives.addLine(new Vec3(x0, y0, z0), new Vec3(x0, y0, z1), coloredCorner ? Argb.multiply(color, 0xFF7777FF) : color, width);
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

    /** 26.4's {@code RectGizmo.fromCuboidFace}. */
    private static Vec3[] faceCorners(Vec3 a, Vec3 b, Direction face) {
        switch (face) {
            case DOWN:
                return new Vec3[] {new Vec3(a.x, a.y, a.z), new Vec3(b.x, a.y, a.z), new Vec3(b.x, a.y, b.z), new Vec3(a.x, a.y, b.z)};
            case UP:
                return new Vec3[] {new Vec3(a.x, b.y, a.z), new Vec3(a.x, b.y, b.z), new Vec3(b.x, b.y, b.z), new Vec3(b.x, b.y, a.z)};
            case NORTH:
                return new Vec3[] {new Vec3(a.x, a.y, a.z), new Vec3(a.x, b.y, a.z), new Vec3(b.x, b.y, a.z), new Vec3(b.x, a.y, a.z)};
            case SOUTH:
                return new Vec3[] {new Vec3(a.x, a.y, b.z), new Vec3(b.x, a.y, b.z), new Vec3(b.x, b.y, b.z), new Vec3(a.x, b.y, b.z)};
            case WEST:
                return new Vec3[] {new Vec3(a.x, a.y, a.z), new Vec3(a.x, a.y, b.z), new Vec3(a.x, b.y, b.z), new Vec3(a.x, b.y, a.z)};
            case EAST:
            default:
                return new Vec3[] {new Vec3(b.x, a.y, a.z), new Vec3(b.x, b.y, a.z), new Vec3(b.x, b.y, b.z), new Vec3(b.x, a.y, b.z)};
        }
    }

    /** JOML's {@code Quaternionf.rotationTo} for unit vectors. */
    private static Quaternion rotationTo(Vector3f from, Vector3f to) {
        float dot = from.dot(to);
        if (dot < -1.0F + 1.0E-6F) {
            // Opposite directions: rotate half a turn around any perpendicular axis.
            return new Quaternion(0.0F, 1.0F, 0.0F, 0.0F);
        }
        Vector3f cross = from.copy();
        cross.cross(to);
        float w = 1.0F + dot;
        float norm = Mth.sqrt(cross.x() * cross.x() + cross.y() * cross.y() + cross.z() * cross.z() + w * w);
        return new Quaternion(cross.x() / norm, cross.y() / norm, cross.z() / norm, w / norm);
    }
}
