package io.github.brainage04.debughudbackport;

import io.github.brainage04.debughudbackport.debug.DebugScreenRenderer;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class DebugHudBackport {
    public static final Logger LOGGER = LogManager.getLogger("debughudbackport");

    private static DebugScreenRenderer renderer;

    private DebugHudBackport() {}

    public static void setRenderer(final DebugScreenRenderer newRenderer) {
        renderer = newRenderer;
    }

    public static DebugScreenRenderer renderer() {
        return renderer;
    }
}
