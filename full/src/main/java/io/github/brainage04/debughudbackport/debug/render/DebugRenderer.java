package io.github.brainage04.debughudbackport.debug.render;

/** 26.4's {@code DebugRenderer.SimpleDebugRenderer}: emits this frame's gizmos. */
public interface DebugRenderer {
    void emitGizmos(double camX, double camY, double camZ, DebugFrustum frustum, float partialTicks);
}
