package io.github.brainage04.debughudbackport.debug.render;

import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.SectionPos;
import net.minecraft.world.level.LightLayer;

/**
 * Where another mod replaces what a debug renderer reads, so that it can say so instead of
 * drawing nothing: Sodium's section graph for the octree, section path and section visibility
 * renderers, and a replaced light engine (Starlight) for the sky light section states.
 */
public final class RendererAvailability {
    private RendererAvailability() {}

    /** Why the section octree and section visibility renderers cannot draw, or null when they can. */
    @Nullable
    public static String sectionGraph() {
        String reason = RenderedSections.unavailableReason();
        return reason == null ? null : "not drawn: " + reason;
    }

    /** Why the section path renderer cannot draw (it also draws the visibility when asked), or null. */
    @Nullable
    public static String sectionPaths() {
        String reason = RenderedSections.pathsUnavailableReason();
        return reason == null ? null : "not drawn: " + reason;
    }

    /** Why the sky light sections renderer cannot draw, or null when it can. */
    @Nullable
    public static String lightSections() {
        return lightSectionStates() ? null : "not drawn: " + LIGHT_REASON;
    }

    /** What the light level renderers leave out when the light engine keeps no section data, or null. */
    @Nullable
    public static String lightSectionLabels() {
        return lightSectionStates() ? null : "section states not drawn: " + LIGHT_REASON;
    }

    private static final String LIGHT_REASON = "the light engine keeps no section data (a lighting mod such as Starlight replaces it)";

    /**
     * Whether the light engine reports sections' states. Vanilla's block light engine always
     * exists, so its states are there for the player's own section; a replaced light engine has
     * none and answers {@code n/a}. The sky light engine is left out of the question: vanilla has
     * none in dimensions without a sky (the Nether, the End), where 26.4 too prints {@code n/a}.
     */
    static boolean lightSectionStates() {
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.level == null || minecraft.player == null) {
            return true;
        }
        return !"n/a".equals(minecraft.level.getLightEngine().getDebugData(LightLayer.BLOCK, SectionPos.of(minecraft.player.blockPosition())));
    }
}
