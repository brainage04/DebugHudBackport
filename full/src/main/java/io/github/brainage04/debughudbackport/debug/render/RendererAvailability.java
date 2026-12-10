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

    /**
     * Whether the light engine reports sections' states. Vanilla's block light engine always
     * exists, so its states are there for the player's own section; a replaced light engine has
     * none and answers {@code n/a}. The sky light engine is left out of the question: 1.16.1 has no
     * sky light in the Nether or the End, while 26.4 has it in the End, so only the block engine
     * reads the same in both versions.
     */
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
