package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.debug.render.Argb;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.util.FrameTimer;
import net.minecraft.util.Mth;

/**
 * 26.4's fps and tps charts ({@code AbstractDebugChart}, {@code FpsDebugChart}, {@code
 * TpsDebugChart}), drawn from 1.16.1's frame timers.
 *
 * <p>26.4 logs each server tick's whole slot (tick method, scheduled tasks, other work and idle
 * time) and stacks those parts; 1.16.1 only logs the tick method's duration. A tick's slot is
 * therefore taken as that duration or the 50 ms tick interval, whichever is longer, and only the
 * tick method part is stacked on it.
 */
public final class DebugCharts {

    private static final double NANOS_PER_MILLI = 1_000_000.0;
    private static final int LIMIT_LINE_COLOR = 0xFF00FFFF;
    private static final int GREEN = 0xFF00FF00;
    private static final int YELLOW = 0xFFFFFF00;
    private static final int RED = 0xFFFF0000;
    private static final float MILLIS_PER_SECOND = 1000.0F;
    private static final double NANOS_PER_SECOND = 1.0E9;
    private static final double YELLOW_TICK_FACTOR = 1.125;
    private static final double RED_TICK_FACTOR = 1.25;
    private static final double YELLOW_FRAME_MILLIS = 28.0;
    private static final double RED_FRAME_MILLIS = 56.0;
    private static final int MAX_FRAMERATE_LIMIT = 250;
    private static final int SIXTY_FPS_LINE_OFFSET = 30;
    private static final int TEXT_BACKGROUND_HEIGHT = 9;
    private static final int CHART_HEIGHT = 60;

    /** 26.4's sample storages and 1.16.1's frame timers both hold 240 samples. */
    private static final int CAPACITY = 240;

    private static final int BACKGROUND = 0x90505050;
    private static final int TEXT_COLOR = 0xFFE0E0E0;
    private static final int WHITE = 0xFFFFFFFF;
    private static final double FPS_CHART_TOP_MS = 1000.0 / 30.0;
    private static final float MS_PER_TICK = 50.0F;
    private static final int TICK_METHOD_COLOR = 0xFF991111;

    private DebugCharts() {}

    public static int width(final int maxWidth) {
        return Math.min(CAPACITY + 2, maxWidth);
    }

    public static void renderFps(
            final PoseStack poseStack,
            final Font font,
            final FrameTimer timer,
            final int left,
            final int width,
            final int bottom) {
        render(poseStack, font, timer, left, width, bottom, false);
        shadedString(poseStack, font, "30 fps", left + 1, bottom - CHART_HEIGHT + 1);
        shadedString(poseStack, font, "60 fps", left + 1, bottom - SIXTY_FPS_LINE_OFFSET + 1);
        horizontalLine(poseStack, left, left + width - 1, bottom - SIXTY_FPS_LINE_OFFSET, WHITE);
        final int framerateLimit = Minecraft.getInstance().options.framerateLimit;
        if (framerateLimit > 0 && framerateLimit <= MAX_FRAMERATE_LIMIT) {
            horizontalLine(
                    poseStack,
                    left,
                    left + width - 1,
                    bottom - sampleHeight(NANOS_PER_SECOND / framerateLimit, false) - 1,
                    LIMIT_LINE_COLOR);
        }
    }

    public static void renderTps(
            final PoseStack poseStack,
            final Font font,
            final FrameTimer timer,
            final int left,
            final int width,
            final int bottom) {
        render(poseStack, font, timer, left, width, bottom, true);
        shadedString(
                poseStack,
                font,
                String.format(Locale.ROOT, "%.1f tps", MILLIS_PER_SECOND / MS_PER_TICK),
                left + 1,
                bottom - CHART_HEIGHT + 1);
    }

    private static void render(
            final PoseStack poseStack,
            final Font font,
            final FrameTimer timer,
            final int left,
            final int width,
            final int bottom,
            final boolean ticks) {
        GuiComponent.fill(poseStack, left, bottom - CHART_HEIGHT, left + width, bottom, BACKGROUND);
        final long[] log = timer.getLog();
        final int size = Math.floorMod(timer.getLogEnd() - timer.getLogStart(), CAPACITY);
        final int startIndex = Math.max(0, CAPACITY - (width - 2));
        final int sampleCount = size - startIndex;
        long avg = 0L;
        long min = Integer.MAX_VALUE;
        long max = Integer.MIN_VALUE;
        for (int i = 0; i < sampleCount; i++) {
            final int x = left + i + 1;
            final long value = log[timer.wrapIndex(timer.getLogStart() + startIndex + i)];
            min = Math.min(min, value);
            max = Math.max(max, value);
            avg += value;
            if (ticks) {
                final long slot = Math.max(value, (long) (MS_PER_TICK * 1_000_000L));
                GuiComponent.fill(
                        poseStack,
                        x,
                        bottom - sampleHeight(slot, true),
                        x + 1,
                        bottom,
                        sampleColor(slot, true));
                GuiComponent.fill(
                        poseStack,
                        x,
                        bottom - sampleHeight(value, true),
                        x + 1,
                        bottom,
                        TICK_METHOD_COLOR);
            } else {
                GuiComponent.fill(
                        poseStack,
                        x,
                        bottom - sampleHeight(value, false),
                        x + 1,
                        bottom,
                        sampleColor(value, false));
            }
        }
        horizontalLine(poseStack, left, left + width - 1, bottom - CHART_HEIGHT, WHITE);
        horizontalLine(poseStack, left, left + width - 1, bottom - 1, WHITE);
        verticalLine(poseStack, left, bottom - CHART_HEIGHT, bottom, WHITE);
        verticalLine(poseStack, left + width - 1, bottom - CHART_HEIGHT, bottom, WHITE);
        if (sampleCount > 0) {
            final String minText = displayString(min) + " min";
            final String avgText = displayString((double) avg / sampleCount) + " avg";
            final String maxText = displayString(max) + " max";
            final int y = bottom - CHART_HEIGHT - 9;
            font.drawShadow(poseStack, minText, left + 2, y, TEXT_COLOR);
            font.drawShadow(
                    poseStack, avgText, left + width / 2 - font.width(avgText) / 2, y, TEXT_COLOR);
            font.drawShadow(
                    poseStack, maxText, left + width - font.width(maxText) - 2, y, TEXT_COLOR);
        }
    }

    private static String displayString(final double nanos) {
        return String.format(Locale.ROOT, "%d ms", (int) Math.round(nanos / NANOS_PER_MILLI));
    }

    private static int sampleHeight(final double nanos, final boolean ticks) {
        final double top = ticks ? MS_PER_TICK : FPS_CHART_TOP_MS;
        return (int) Math.round(nanos / NANOS_PER_MILLI * CHART_HEIGHT / top);
    }

    private static int sampleColor(final long nanos, final boolean ticks) {
        final double ms = nanos / 1_000_000.0;
        return ticks
                ? sampleColor(
                        ms,
                        MS_PER_TICK,
                        GREEN,
                        MS_PER_TICK * YELLOW_TICK_FACTOR,
                        YELLOW,
                        MS_PER_TICK * RED_TICK_FACTOR,
                        RED)
                : sampleColor(ms, 0.0, GREEN, YELLOW_FRAME_MILLIS, YELLOW, RED_FRAME_MILLIS, RED);
    }

    private static int sampleColor(
            final double rawSample,
            final double min,
            final int minColor,
            final double mid,
            final int midColor,
            final double max,
            final int maxColor) {
        final double sample = Mth.clamp(rawSample, min, max);
        return sample < mid
                ? Argb.srgbLerp((float) ((sample - min) / (mid - min)), minColor, midColor)
                : Argb.srgbLerp((float) ((sample - mid) / (max - mid)), midColor, maxColor);
    }

    private static void shadedString(
            final PoseStack poseStack,
            final Font font,
            final String text,
            final int x,
            final int y) {
        GuiComponent.fill(
                poseStack, x, y, x + font.width(text) + 1, y + TEXT_BACKGROUND_HEIGHT, BACKGROUND);
        font.draw(poseStack, text, x + 1, y + 1, TEXT_COLOR);
    }

    private static void horizontalLine(
            final PoseStack poseStack, final int x0, final int x1, final int y, final int color) {
        GuiComponent.fill(poseStack, Math.min(x0, x1), y, Math.max(x0, x1) + 1, y + 1, color);
    }

    private static void verticalLine(
            final PoseStack poseStack, final int x, final int y0, final int y1, final int color) {
        GuiComponent.fill(poseStack, x, Math.min(y0, y1) + 1, x + 1, Math.max(y0, y1), color);
    }
}
