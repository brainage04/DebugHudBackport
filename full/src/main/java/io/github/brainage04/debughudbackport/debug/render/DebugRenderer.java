package io.github.brainage04.debughudbackport.debug.render;

public interface DebugRenderer {
    void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks);
}
