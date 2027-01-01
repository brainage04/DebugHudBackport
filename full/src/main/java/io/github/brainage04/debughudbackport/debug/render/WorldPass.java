package io.github.brainage04.debughudbackport.debug.render;

import com.mojang.math.Matrix4f;
import net.minecraft.client.Camera;
import org.jetbrains.annotations.Nullable;

public final class WorldPass {
    @Nullable private static Matrix4f modelView;
    @Nullable private static Camera camera;

    private WorldPass() {}

    public static void record(final Matrix4f newModelView, final Camera newCamera) {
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
