package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.math.Matrix4f;
import java.nio.IntBuffer;
import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.util.Mth;
import net.minecraft.util.profiling.ProfileResults;
import net.minecraft.util.profiling.ResultField;
import org.lwjgl.BufferUtils;
import org.lwjgl.opengl.GL11;

/**
 * 26.4's profiler pie chart ({@code ProfilerPieChart} and {@code GuiProfilerChartRenderer}), drawn
 * in GUI coordinates so it follows the GUI scale, instead of 1.16.1's window-pixel pie.
 */
public final class ProfilerPieChart {

    private static final double PERCENT_SCALE = 100.0;
    private static final float PIE_DEPTH_SQUASH = 0.5F;
    private static final int OPAQUE_ALPHA = 255;
    private static final int PERCENTAGE_RIGHT_MARGIN = 50;
    private static final int SCISSOR_HEIGHT_INDEX = 3;
    private static final DecimalFormat PERCENTAGE_FORMAT =
            new DecimalFormat("##0.00", DecimalFormatSymbols.getInstance(Locale.ROOT));
    private static final int RADIUS = 105;
    private static final int PIE_CHART_THICKNESS = 10;
    private static final int MARGIN = 5;
    private static final int HALF_WIDTH = 130;
    private static final int CHART_HALF_SIZE_Y = 62;
    private static final int SUBSEQUENT_LINES_INDENT = 10;
    private static final int LINE_HEIGHT = 9;
    private static final int BACKGROUND = 0x90505050;

    /** 1.16.1's fps/tps charts: 60 pixels plus the min/avg/max line (26.4's getFullHeight()). */
    public static final int CHART_FULL_HEIGHT = 60 + 9;

    public static final int DEFAULT_BOTTOM_OFFSET = 10;
    private static final IntBuffer SAVED_SCISSOR_BOX = BufferUtils.createIntBuffer(4);

    private ProfilerPieChart() {}

    public static void render(
            final PoseStack poseStack,
            final Font font,
            final ProfileResults results,
            final String treePath,
            final int scaledScreenWidth,
            final int scaledScreenHeight,
            final int bottomOffset) {
        final List<ResultField> list = results.getTimes(treePath);
        final ResultField currentNode = list.remove(0);
        final int chartCenterX = scaledScreenWidth - HALF_WIDTH - 10;
        final int left = chartCenterX - HALF_WIDTH;
        final int right = chartCenterX + HALF_WIDTH;
        final int textUnderChartHeight = list.size() * LINE_HEIGHT;
        final int bottom = scaledScreenHeight - bottomOffset - MARGIN;
        final int textStartY = bottom - textUnderChartHeight;
        final int chartCenterY = textStartY - CHART_HALF_SIZE_Y - MARGIN;
        final String globalPercentage =
                PERCENTAGE_FORMAT.format(currentNode.globalPercentage) + "%";
        final int globalPercentageWidth = font.width(globalPercentage);
        final int zeroPrefixWidth = font.width("[0] ");
        final int topTextMaxWidth = right - globalPercentageWidth - MARGIN - left - zeroPrefixWidth;
        final String currentNodeName = ProfileResults.demanglePath(currentNode.name);
        final List<String> currentNodeNameLines =
                splitNodeName(
                        font,
                        currentNodeName,
                        topTextMaxWidth,
                        topTextMaxWidth - SUBSEQUENT_LINES_INDENT);
        final int currentNodeNameTop =
                chartCenterY - CHART_HALF_SIZE_Y - (currentNodeNameLines.size() - 1) * LINE_HEIGHT;

        GuiComponent.fill(
                poseStack,
                left - MARGIN,
                currentNodeNameTop - MARGIN,
                right + MARGIN,
                bottom + MARGIN,
                BACKGROUND);
        // 26.4 renders the pie into a texture covering exactly this region, which clips it.
        final boolean scissorWasEnabled =
                pushScissor(
                        left,
                        chartCenterY - CHART_HALF_SIZE_Y + 10,
                        right,
                        chartCenterY + CHART_HALF_SIZE_Y);
        renderPie(poseStack, list, chartCenterX, chartCenterY);
        popScissor(scissorWasEnabled);

        String firstLineText = "";
        if (!"unspecified".equals(currentNodeName) && !"root".equals(currentNodeName)) {
            firstLineText = "[0] ";
        }
        firstLineText += currentNodeNameLines.get(0);
        font.drawShadow(poseStack, firstLineText, left, currentNodeNameTop, 0xFFFFFFFF);
        for (int i = 1; i < currentNodeNameLines.size(); i++) {
            font.drawShadow(
                    poseStack,
                    currentNodeNameLines.get(i),
                    left + SUBSEQUENT_LINES_INDENT + zeroPrefixWidth,
                    currentNodeNameTop + i * LINE_HEIGHT,
                    0xFFFFFFFF);
        }
        font.drawShadow(
                poseStack,
                globalPercentage,
                right - globalPercentageWidth,
                currentNodeNameTop,
                0xFFFFFFFF);

        for (int i = 0; i < list.size(); i++) {
            final ResultField result = list.get(i);
            final String prefix = "unspecified".equals(result.name) ? "[?] " : "[" + (i + 1) + "] ";
            final int textY = textStartY + i * LINE_HEIGHT;
            final int color = result.getColor();
            font.drawShadow(poseStack, prefix + result.name, left, textY, color);
            final String percentage = PERCENTAGE_FORMAT.format(result.percentage) + "%";
            font.drawShadow(
                    poseStack,
                    percentage,
                    right - PERCENTAGE_RIGHT_MARGIN - font.width(percentage),
                    textY,
                    color);
            final String global = PERCENTAGE_FORMAT.format(result.globalPercentage) + "%";
            font.drawShadow(poseStack, global, right - font.width(global), textY, color);
        }
    }

    private static void renderPie(
            final PoseStack poseStack,
            final List<ResultField> slices,
            final int centerX,
            final int centerY) {
        final Matrix4f pose = poseStack.last().pose();
        final Tesselator tesselator = Tesselator.getInstance();
        final BufferBuilder buffer = tesselator.getBuilder();
        RenderSystem.disableTexture();
        RenderSystem.disableCull();
        double totalPercentage = 0.0;
        for (ResultField slice : slices) {
            final double slicePercentage = slice.percentage;
            final double startPercentage = totalPercentage;
            totalPercentage += slicePercentage;
            final int steps = Mth.floor(slicePercentage / 4.0) + 1;
            final int color = slice.getColor();
            final int r = color >> 16 & 0xFF;
            final int g = color >> 8 & 0xFF;
            final int b = color & 0xFF;

            buffer.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
            buffer.vertex(pose, centerX, centerY, 0.0F).color(r, g, b, OPAQUE_ALPHA).endVertex();
            for (int j = steps; j >= 0; j--) {
                final float angle = angle(startPercentage, slicePercentage, j, steps);
                buffer.vertex(
                                pose,
                                centerX + Mth.sin(angle) * RADIUS,
                                centerY + Mth.cos(angle) * RADIUS * PIE_DEPTH_SQUASH,
                                0.0F)
                        .color(r, g, b, OPAQUE_ALPHA)
                        .endVertex();
            }
            tesselator.end();

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int j = steps; j > 0; j--) {
                final float angle0 = angle(startPercentage, slicePercentage, j, steps);
                final float x0 = centerX + Mth.sin(angle0) * RADIUS;
                final float y0 = Mth.cos(angle0) * RADIUS * 0.5F;
                final float angle1 = angle(startPercentage, slicePercentage, j - 1, steps);
                final float x1 = centerX + Mth.sin(angle1) * RADIUS;
                final float y1 = Mth.cos(angle1) * RADIUS * 0.5F;
                if ((y0 + y1) / 2.0F >= 0.0F) {
                    buffer.vertex(pose, x0, centerY + y0, 0.0F)
                            .color(r / 2, g / 2, b / 2, OPAQUE_ALPHA)
                            .endVertex();
                    buffer.vertex(pose, x0, centerY + y0 + PIE_CHART_THICKNESS, 0.0F)
                            .color(r / 2, g / 2, b / 2, OPAQUE_ALPHA)
                            .endVertex();
                    buffer.vertex(pose, x1, centerY + y1 + PIE_CHART_THICKNESS, 0.0F)
                            .color(r / 2, g / 2, b / 2, OPAQUE_ALPHA)
                            .endVertex();
                    buffer.vertex(pose, x1, centerY + y1, 0.0F)
                            .color(r / 2, g / 2, b / 2, OPAQUE_ALPHA)
                            .endVertex();
                }
            }
            tesselator.end();
        }
        RenderSystem.enableCull();
        RenderSystem.enableTexture();
    }

    /**
     * Clips drawing to a GUI-coordinate rectangle (GL scissor works in window pixels, bottom-up),
     * within any scissor the caller has already set. Returns whether one was set.
     */
    private static boolean pushScissor(final int x0, final int y0, final int x1, final int y1) {
        final Window window = Minecraft.getInstance().getWindow();
        final double scale = DebugOverlayScale.scale();
        int left = (int) Math.round(x0 * scale);
        int bottom = (int) Math.round(window.getHeight() - y1 * scale);
        int right = left + (int) Math.round((x1 - x0) * scale);
        int top = bottom + (int) Math.round((y1 - y0) * scale);
        final boolean wasEnabled = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        if (wasEnabled) {
            GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, SAVED_SCISSOR_BOX);
            left = Math.max(left, SAVED_SCISSOR_BOX.get(0));
            bottom = Math.max(bottom, SAVED_SCISSOR_BOX.get(1));
            right = Math.min(right, SAVED_SCISSOR_BOX.get(0) + SAVED_SCISSOR_BOX.get(2));
            top =
                    Math.min(
                            top,
                            SAVED_SCISSOR_BOX.get(1) + SAVED_SCISSOR_BOX.get(SCISSOR_HEIGHT_INDEX));
        } else {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
        GL11.glScissor(left, bottom, Math.max(0, right - left), Math.max(0, top - bottom));
        return wasEnabled;
    }

    private static void popScissor(final boolean wasEnabled) {
        if (wasEnabled) {
            GL11.glScissor(
                    SAVED_SCISSOR_BOX.get(0),
                    SAVED_SCISSOR_BOX.get(1),
                    SAVED_SCISSOR_BOX.get(2),
                    SAVED_SCISSOR_BOX.get(SCISSOR_HEIGHT_INDEX));
        } else {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }

    private static float angle(
            final double startPercentage,
            final double slicePercentage,
            final int step,
            final int steps) {
        return (float)
                ((startPercentage + slicePercentage * step / steps)
                        * (Math.PI * 2)
                        / PERCENT_SCALE);
    }

    private static List<String> splitNodeName(
            final Font font,
            final String nodeName,
            final int firstLineMaxWidth,
            final int maxWidth) {
        final String[] parts = nodeName.split("\\.");
        final List<String> lines = new ArrayList<>();
        String currentLine = "";
        int index = 0;
        while (index < parts.length) {
            final String part = (index != 0 ? "." : "") + parts[index];
            final String newLine = currentLine + part;
            if (font.width(newLine) > (lines.isEmpty() ? firstLineMaxWidth : maxWidth)) {
                if (currentLine.isEmpty()) {
                    lines.add(part);
                    index++;
                } else {
                    lines.add(currentLine);
                    currentLine = "";
                }
            } else {
                currentLine = newLine;
                index++;
            }
        }
        // An empty name (1.16.1's root node) still needs one line to draw.
        if (!currentLine.isEmpty() || lines.isEmpty()) {
            lines.add(currentLine);
        }
        return lines;
    }
}
