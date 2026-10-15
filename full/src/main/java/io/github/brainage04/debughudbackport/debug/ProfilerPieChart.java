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
 * 26.4's profiler pie chart ({@code ProfilerPieChart} and {@code GuiProfilerChartRenderer}),
 * drawn in GUI coordinates so it follows the GUI scale, instead of 1.16.1's window-pixel pie.
 */
public final class ProfilerPieChart {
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
    /** The caller's scissor box while the pie is clipped; only touched on the render thread. */
    private static final IntBuffer SAVED_SCISSOR_BOX = BufferUtils.createIntBuffer(4);

    private ProfilerPieChart() {}

    /** Draws the chart for the node at {@code treePath} with its bottom edge {@code bottomOffset} above the screen bottom. */
    public static void render(
            PoseStack poseStack,
            Font font,
            ProfileResults results,
            String treePath,
            int scaledScreenWidth,
            int scaledScreenHeight,
            int bottomOffset) {
        List<ResultField> list = results.getTimes(treePath);
        ResultField currentNode = list.remove(0);
        int chartCenterX = scaledScreenWidth - HALF_WIDTH - 10;
        int left = chartCenterX - HALF_WIDTH;
        int right = chartCenterX + HALF_WIDTH;
        int textUnderChartHeight = list.size() * LINE_HEIGHT;
        int bottom = scaledScreenHeight - bottomOffset - MARGIN;
        int textStartY = bottom - textUnderChartHeight;
        int chartCenterY = textStartY - CHART_HALF_SIZE_Y - MARGIN;
        String globalPercentage = PERCENTAGE_FORMAT.format(currentNode.globalPercentage) + "%";
        int globalPercentageWidth = font.width(globalPercentage);
        int zeroPrefixWidth = font.width("[0] ");
        int topTextMaxWidth = right - globalPercentageWidth - MARGIN - left - zeroPrefixWidth;
        String currentNodeName = ProfileResults.demanglePath(currentNode.name);
        List<String> currentNodeNameLines =
                splitNodeName(font, currentNodeName, topTextMaxWidth, topTextMaxWidth - SUBSEQUENT_LINES_INDENT);
        int currentNodeNameTop = chartCenterY - CHART_HALF_SIZE_Y - (currentNodeNameLines.size() - 1) * LINE_HEIGHT;

        GuiComponent.fill(poseStack, left - MARGIN, currentNodeNameTop - MARGIN, right + MARGIN, bottom + MARGIN, BACKGROUND);
        // 26.4 renders the pie into a texture covering exactly this region, which clips it.
        boolean scissorWasEnabled = pushScissor(left, chartCenterY - CHART_HALF_SIZE_Y + 10, right, chartCenterY + CHART_HALF_SIZE_Y);
        renderPie(poseStack, list, chartCenterX, chartCenterY);
        popScissor(scissorWasEnabled);

        String firstLineText = "";
        if (!"unspecified".equals(currentNodeName) && !"root".equals(currentNodeName)) {
            firstLineText = "[0] ";
        }
        firstLineText += currentNodeNameLines.get(0);
        font.drawShadow(poseStack, firstLineText, left, currentNodeNameTop, 0xFFFFFFFF);
        for (int i = 1; i < currentNodeNameLines.size(); i++) {
            font.drawShadow(poseStack, currentNodeNameLines.get(i), left + SUBSEQUENT_LINES_INDENT + zeroPrefixWidth,
                    currentNodeNameTop + i * LINE_HEIGHT, 0xFFFFFFFF);
        }
        font.drawShadow(poseStack, globalPercentage, right - globalPercentageWidth, currentNodeNameTop, 0xFFFFFFFF);

        for (int i = 0; i < list.size(); i++) {
            ResultField result = list.get(i);
            String prefix = "unspecified".equals(result.name) ? "[?] " : "[" + (i + 1) + "] ";
            int textY = textStartY + i * LINE_HEIGHT;
            int color = result.getColor();
            font.drawShadow(poseStack, prefix + result.name, left, textY, color);
            String percentage = PERCENTAGE_FORMAT.format(result.percentage) + "%";
            font.drawShadow(poseStack, percentage, right - 50 - font.width(percentage), textY, color);
            String global = PERCENTAGE_FORMAT.format(result.globalPercentage) + "%";
            font.drawShadow(poseStack, global, right - font.width(global), textY, color);
        }
    }

    /** The slices as triangle fans, plus a darker 10-pixel rim along the front (lower) half. */
    private static void renderPie(PoseStack poseStack, List<ResultField> slices, int centerX, int centerY) {
        Matrix4f pose = poseStack.last().pose();
        Tesselator tesselator = Tesselator.getInstance();
        BufferBuilder buffer = tesselator.getBuilder();
        RenderSystem.disableTexture();
        RenderSystem.disableCull();
        double totalPercentage = 0.0;
        for (ResultField slice : slices) {
            double slicePercentage = slice.percentage;
            double startPercentage = totalPercentage;
            totalPercentage += slicePercentage;
            int steps = Mth.floor(slicePercentage / 4.0) + 1;
            int color = slice.getColor();
            int r = color >> 16 & 0xFF;
            int g = color >> 8 & 0xFF;
            int b = color & 0xFF;

            buffer.begin(GL11.GL_TRIANGLE_FAN, DefaultVertexFormat.POSITION_COLOR);
            buffer.vertex(pose, centerX, centerY, 0.0F).color(r, g, b, 255).endVertex();
            for (int j = steps; j >= 0; j--) {
                float angle = angle(startPercentage, slicePercentage, j, steps);
                buffer.vertex(pose, centerX + Mth.sin(angle) * RADIUS, centerY + Mth.cos(angle) * RADIUS * 0.5F, 0.0F)
                        .color(r, g, b, 255)
                        .endVertex();
            }
            tesselator.end();

            buffer.begin(GL11.GL_QUADS, DefaultVertexFormat.POSITION_COLOR);
            for (int j = steps; j > 0; j--) {
                float angle0 = angle(startPercentage, slicePercentage, j, steps);
                float x0 = centerX + Mth.sin(angle0) * RADIUS;
                float y0 = Mth.cos(angle0) * RADIUS * 0.5F;
                float angle1 = angle(startPercentage, slicePercentage, j - 1, steps);
                float x1 = centerX + Mth.sin(angle1) * RADIUS;
                float y1 = Mth.cos(angle1) * RADIUS * 0.5F;
                if ((y0 + y1) / 2.0F >= 0.0F) {
                    buffer.vertex(pose, x0, centerY + y0, 0.0F).color(r / 2, g / 2, b / 2, 255).endVertex();
                    buffer.vertex(pose, x0, centerY + y0 + PIE_CHART_THICKNESS, 0.0F).color(r / 2, g / 2, b / 2, 255).endVertex();
                    buffer.vertex(pose, x1, centerY + y1 + PIE_CHART_THICKNESS, 0.0F).color(r / 2, g / 2, b / 2, 255).endVertex();
                    buffer.vertex(pose, x1, centerY + y1, 0.0F).color(r / 2, g / 2, b / 2, 255).endVertex();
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
    private static boolean pushScissor(int x0, int y0, int x1, int y1) {
        Window window = Minecraft.getInstance().getWindow();
        double scale = DebugOverlayScale.scale();
        int left = (int) Math.round(x0 * scale);
        int bottom = (int) Math.round(window.getHeight() - y1 * scale);
        int right = left + (int) Math.round((x1 - x0) * scale);
        int top = bottom + (int) Math.round((y1 - y0) * scale);
        boolean wasEnabled = GL11.glIsEnabled(GL11.GL_SCISSOR_TEST);
        if (wasEnabled) {
            GL11.glGetIntegerv(GL11.GL_SCISSOR_BOX, SAVED_SCISSOR_BOX);
            left = Math.max(left, SAVED_SCISSOR_BOX.get(0));
            bottom = Math.max(bottom, SAVED_SCISSOR_BOX.get(1));
            right = Math.min(right, SAVED_SCISSOR_BOX.get(0) + SAVED_SCISSOR_BOX.get(2));
            top = Math.min(top, SAVED_SCISSOR_BOX.get(1) + SAVED_SCISSOR_BOX.get(3));
        } else {
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
        }
        GL11.glScissor(left, bottom, Math.max(0, right - left), Math.max(0, top - bottom));
        return wasEnabled;
    }

    /** Restores the scissor state {@link #pushScissor} found. */
    private static void popScissor(boolean wasEnabled) {
        if (wasEnabled) {
            GL11.glScissor(SAVED_SCISSOR_BOX.get(0), SAVED_SCISSOR_BOX.get(1), SAVED_SCISSOR_BOX.get(2), SAVED_SCISSOR_BOX.get(3));
        } else {
            GL11.glDisable(GL11.GL_SCISSOR_TEST);
        }
    }

    private static float angle(double startPercentage, double slicePercentage, int step, int steps) {
        return (float) ((startPercentage + slicePercentage * step / steps) * (Math.PI * 2) / 100.0);
    }

    /** Wraps a dotted profiler path at its dots, like 26.4. */
    private static List<String> splitNodeName(Font font, String nodeName, int firstLineMaxWidth, int maxWidth) {
        String[] parts = nodeName.split("\\.");
        List<String> lines = new ArrayList<>();
        String currentLine = "";
        int index = 0;
        while (index < parts.length) {
            String part = (index != 0 ? "." : "") + parts[index];
            String newLine = currentLine + part;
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
