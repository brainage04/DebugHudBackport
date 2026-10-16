package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.math.Matrix4f;
import javax.annotation.Nullable;
import net.minecraft.client.Camera;

/** The camera and view rotation of the frame's world pass, for drawing after it. */
public final class WorldPass {
    @Nullable
    private static Matrix4f modelView;
    @Nullable
    private static Camera camera;

    private WorldPass() {}

    public static void record(Matrix4f newModelView, Camera newCamera) {
        modelView = newModelView.copy();
        camera = newCamera;
    }

    public static Matrix4f modelView() {
        return modelView;
    }

    @Nullable
    public static Camera camera() {
        return camera;
    }
}
