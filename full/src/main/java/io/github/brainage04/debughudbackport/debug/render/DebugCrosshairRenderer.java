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
        Gizmos.line(origin, x, 0xFF000000, 4.0F);
        Gizmos.line(origin, y, 0xFF000000, 4.0F);
        Gizmos.line(origin, z, 0xFF000000, 4.0F);
        Gizmos.line(origin, x, 0xFFFF0000, 2.0F);
        Gizmos.line(origin, y, 0xFF00FF00, 2.0F);
        Gizmos.line(origin, z, 0xFF7F7FFF, 2.0F);
        GizmoRenderer.render(modelView, hudProjection, cameraPos, false);
    }
}
