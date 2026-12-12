package io.github.brainage04.debughudbackport.debug.render;

import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;
import org.jetbrains.annotations.Nullable;

public final class RendererAvailability {
    private RendererAvailability() {}

    @Nullable
    public static String sectionGraph() {
        final String reason = RenderedSections.unavailableReason();
        return reason == null ? null : "not drawn: " + reason;
    }

    @Nullable
    public static String sectionPaths() {
        final String reason = RenderedSections.pathsUnavailableReason();
        return reason == null ? null : "not drawn: " + reason;
    }

    @Nullable
    public static String lightSections() {
        return lightSectionStates() ? null : "not drawn: " + LIGHT_REASON;
    }

    @Nullable
    public static String lightSectionLabels() {
        return lightSectionStates() ? null : "section states not drawn: " + LIGHT_REASON;
    }

    private static final String LIGHT_REASON =
            "the light engine keeps no section data (a lighting mod such as Starlight replaces it)";

    static boolean lightSectionStates() {
        final Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return true;
        }
        return !"n/a"
                .equals(
                        minecraft
                                .level
                                .getLightEngine()
                                .getDebugData(
                                        LightLayer.BLOCK,
                                        SectionPos.of(minecraft.player.blockPosition())));
    }
}
