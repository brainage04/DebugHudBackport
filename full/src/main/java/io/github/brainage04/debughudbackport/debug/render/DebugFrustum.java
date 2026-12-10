package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;
import net.minecraft.world.phys.AABB;

/**
 * The view frustum in world coordinates, with 26.4's three-way box test (inside, intersecting,
 * outside) that 1.16.1's {@code Frustum} lacks.
 */
public final class DebugFrustum {
    public static final int INSIDE = -2;
    public static final int INTERSECT = -1;
    public static final int OUTSIDE = -3;

    private final double[][] planes = new double[6][4];
    private final double camX;
    private final double camY;
    private final double camZ;

    public DebugFrustum(
            final Matrix4f modelView,
            final Matrix4f projection,
            final double camX,
            final double camY,
            final double camZ) {
        this.camX = camX;
        this.camY = camY;
        this.camZ = camZ;
        final Matrix4f matrix = projection.copy();
        matrix.multiply(modelView);
        // Rows of the combined matrix, read by transforming the unit vectors.
        final float[][] columns = new float[4][];
        for (int i = 0; i < 4; i++) {
            final Vector4f unit =
                    new Vector4f(i == 0 ? 1 : 0, i == 1 ? 1 : 0, i == 2 ? 1 : 0, i == 3 ? 1 : 0);
            unit.transform(matrix);
            columns[i] = new float[] {unit.x(), unit.y(), unit.z(), unit.w()};
        }
        for (int plane = 0; plane < 6; plane++) {
            final int row = plane / 2;
            final double sign = plane % 2 == 0 ? 1.0 : -1.0;
            for (int column = 0; column < 4; column++) {
                this.planes[plane][column] = columns[column][3] + sign * columns[column][row];
            }
        }
    }

    public boolean isVisible(final AABB box) {
        return this.cubeInFrustum(box.minX, box.minY, box.minZ, box.maxX, box.maxY, box.maxZ)
                != OUTSIDE;
    }

    public int cubeInFrustum(
            final double minX,
            final double minY,
            final double minZ,
            final double maxX,
            final double maxY,
            final double maxZ) {
        final double x0 = minX - this.camX;
        final double y0 = minY - this.camY;
        final double z0 = minZ - this.camZ;
        final double x1 = maxX - this.camX;
        final double y1 = maxY - this.camY;
        final double z1 = maxZ - this.camZ;
        boolean inside = true;
        for (double[] plane : this.planes) {
            final double nearX = plane[0] < 0 ? x1 : x0;
            final double nearY = plane[1] < 0 ? y1 : y0;
            final double nearZ = plane[2] < 0 ? z1 : z0;
            final double farX = plane[0] < 0 ? x0 : x1;
            final double farY = plane[1] < 0 ? y0 : y1;
            final double farZ = plane[2] < 0 ? z0 : z1;
            if (plane[0] * farX + plane[1] * farY + plane[2] * farZ + plane[3] < 0) {
                return OUTSIDE;
            }
            if (plane[0] * nearX + plane[1] * nearY + plane[2] * nearZ + plane[3] < 0) {
                inside = false;
            }
        }
        return inside ? INSIDE : INTERSECT;
    }
}
