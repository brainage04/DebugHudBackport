package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.math.Matrix4f;
import com.mojang.math.Vector4f;
import net.minecraft.world.phys.AABB;

/**
 * The view frustum in world coordinates, with 26.4's three-way box test (inside, intersecting,
 * outside) that 1.16.1's {@code Frustum} lacks.
 */
public final class DebugFrustum {

    private static final int PLANE_COUNT = 6;
    private static final int PLANE_COMPONENTS = 4;
    private static final int MATRIX_SIZE = 4;
    private static final int W_ROW_INDEX = 3;
    private static final int PLANE_DISTANCE_INDEX = 3;
    public static final int INSIDE = -2;
    public static final int INTERSECT = -1;
    public static final int OUTSIDE = -3;

    private final double[][] planes = new double[PLANE_COUNT][PLANE_COMPONENTS];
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
        final float[][] columns = new float[MATRIX_SIZE][];
        for (int i = 0; i < MATRIX_SIZE; i++) {
            final Vector4f unit =
                    new Vector4f(i == 0 ? 1 : 0, i == 1 ? 1 : 0, i == 2 ? 1 : 0, i == 3 ? 1 : 0);
            unit.transform(matrix);
            columns[i] = new float[] {unit.x(), unit.y(), unit.z(), unit.w()};
        }
        for (int plane = 0; plane < PLANE_COUNT; plane++) {
            final int row = plane / 2;
            final double sign = plane % 2 == 0 ? 1.0 : -1.0;
            for (int column = 0; column < MATRIX_SIZE; column++) {
                this.planes[plane][column] =
                        columns[column][W_ROW_INDEX] + sign * columns[column][row];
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
            if (plane[0] * farX + plane[1] * farY + plane[2] * farZ + plane[PLANE_DISTANCE_INDEX]
                    < 0) {
                return OUTSIDE;
            }
            if (plane[0] * nearX + plane[1] * nearY + plane[2] * nearZ + plane[PLANE_DISTANCE_INDEX]
                    < 0) {
                inside = false;
            }
        }
        return inside ? INSIDE : INTERSECT;
    }
}
