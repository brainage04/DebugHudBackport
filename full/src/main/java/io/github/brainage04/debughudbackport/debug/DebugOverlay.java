package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.render.ChunkLoadStatusMap;
import io.github.brainage04.debughudbackport.screen.DebugOptionsScreen;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.util.profiling.ProfileResults;
import org.lwjgl.opengl.GL11;

/**
 * Unlike 1.16.1's F3 screen it needs no world: {@link #renderOnTop} runs every frame after the
 * screen and the toasts, and every entry guards itself against a missing level, player or camera.
 */
public final class DebugOverlay {
    private static boolean gameLoadFinished;

    private DebugOverlay() {}

    /**
     * Called when the game's first resource load is done; 26.4 draws nothing before ({@code
     * Minecraft.isGameLoadFinished}), so not over the Mojang logo.
     */
    public static void gameLoadFinished() {
        gameLoadFinished = true;
    }

    /**
     * Draws the overlay over everything else, except while the Debug Options screen is open: that
     * screen draws the overlay itself, as its background, as in 26.4.
     */
    public static void renderOnTop() {
        if (!(Minecraft.getInstance().screen instanceof DebugOptionsScreen)) {
            render(new PoseStack());
        }
    }

    /**
     * Draws the overlay when the game has loaded and the GUI is shown: not hidden with F1, unless a
     * screen is open (1.16.1 draws screens even then, as 26.4 does).
     */
    public static void render(final PoseStack poseStack) {
        final Minecraft minecraft = Minecraft.getInstance();
        if (!gameLoadFinished || minecraft.options.hideGui && minecraft.screen == null) {
            return;
        }
        final DebugScreenEntryList entries = DebugHudBackportClient.entries();
        if (entries.getCurrentlyEnabled().isEmpty()) {
            DebugHudBackport.renderer().clearColumnCache();
            return;
        }

        // A neutral GUI state: the toasts and screens before leave their own behind. Font's text
        // render type tests depth (LEQUAL) whatever is set here, and the screen and the toasts
        // (drawn 800 nearer) leave depth behind, so clear it with writes on: the overlay is on top.
        RenderSystem.depthMask(true);
        RenderSystem.clear(GL11.GL_DEPTH_BUFFER_BIT, Minecraft.ON_OSX);
        RenderSystem.enableDepthTest();
        RenderSystem.depthFunc(GL11.GL_LEQUAL);
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.enableAlphaTest();
        RenderSystem.defaultAlphaFunc();
        RenderSystem.enableTexture();
        RenderSystem.color4f(1.0F, 1.0F, 1.0F, 1.0F);

        DebugOverlayScale.push();
        DebugHudBackport.renderer().render(poseStack, null);
        final int width = DebugOverlayScale.width();
        final int height = DebugOverlayScale.height();
        final boolean overlayVisible = minecraft.options.renderDebug;
        int bottomOffset = ProfilerPieChart.DEFAULT_BOTTOM_OFFSET;
        if (overlayVisible && minecraft.options.renderFpsChart) {
            final int chartWidth = DebugCharts.width(width / 2);
            DebugCharts.renderFps(
                    poseStack, minecraft.font, minecraft.getFrameTimer(), 0, chartWidth, height);
            final IntegratedServer server = minecraft.getSingleplayerServer();
            if (server != null) {
                DebugCharts.renderTps(
                        poseStack,
                        minecraft.font,
                        server.getFrameTimer(),
                        width - chartWidth,
                        chartWidth,
                        height);
            }
            bottomOffset = ProfilerPieChart.CHART_FULL_HEIGHT;
        }
        if (entries.isCurrentlyEnabled(DebugScreenEntries.VISUALIZE_CHUNKS_ON_SERVER)) {
            ChunkLoadStatusMap.render(poseStack, width / 2, height / 2);
        }
        final ProfileResults results = minecraft.fpsPieResults;
        if (results != null && overlayVisible && minecraft.options.renderDebugCharts) {
            minecraft.getProfiler().push("profilerPie");
            ProfilerPieChart.render(
                    poseStack,
                    minecraft.font,
                    results,
                    minecraft.debugPath,
                    width,
                    height,
                    bottomOffset);
            minecraft.getProfiler().pop();
        }
        DebugOverlayScale.pop();

        RenderSystem.disableBlend();
        RenderSystem.enableDepthTest();
    }
}
