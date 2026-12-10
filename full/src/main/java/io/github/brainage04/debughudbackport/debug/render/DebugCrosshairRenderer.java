package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.math.Matrix4f;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;

/**
 * 26.4's 3D crosshair: the world axes (x red, y green, z blue), outlined in black, drawn one block
 * in front of the camera. As in 26.4's {@code GameRenderer.render3dHud} it is drawn after the hand,
 * with the HUD projection (the hand's, so the Speed and sprint field of view changes do not resize
 * it and view bobbing does not move it) and without fog. 1.16.1 draws its version in the GUI
 * instead.
 */
public final class DebugCrosshairRenderer {

    private static final int OUTLINE_COLOR = 0xFF000000;
    private static final int X_AXIS_COLOR = 0xFFFF0000;
    private static final int Y_AXIS_COLOR = 0xFF00FF00;
    private static final int Z_AXIS_COLOR = 0xFF7F7FFF;
    private static final float OUTLINE_WIDTH = 4.0F;
    private static final float CROSSHAIR_SCALE = 0.01F;

    private DebugCrosshairRenderer() {}

    public static void render(
            final Matrix4f modelView, final Matrix4f hudProjection, final Camera camera) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Vec3 cameraPos = camera.getPosition();
        final Vec3 forward = new Vec3(camera.getLookVector());
        final Vec3 origin = cameraPos.add(forward);
        final double length = CROSSHAIR_SCALE * minecraft.getWindow().getGuiScale();
        final Vec3 x = origin.add(length, 0.0, 0.0);
        final Vec3 y = origin.add(0.0, length, 0.0);
        final Vec3 z = origin.add(0.0, 0.0, length);
        Gizmos.line(origin, x, OUTLINE_COLOR, OUTLINE_WIDTH);
        Gizmos.line(origin, y, OUTLINE_COLOR, OUTLINE_WIDTH);
        Gizmos.line(origin, z, OUTLINE_COLOR, OUTLINE_WIDTH);
        Gizmos.line(origin, x, X_AXIS_COLOR, 2.0F);
        Gizmos.line(origin, y, Y_AXIS_COLOR, 2.0F);
        Gizmos.line(origin, z, Z_AXIS_COLOR, 2.0F);
        GizmoRenderer.render(modelView, hudProjection, cameraPos, false);
    }
}
