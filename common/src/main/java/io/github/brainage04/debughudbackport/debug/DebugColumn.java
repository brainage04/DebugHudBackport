package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.gui.Font;

/**
 * One side of the debug screen. Groups are stacked top-down; the groups placed last frame are
 * remembered so they keep their column instead of jumping sides as heights change.
 */
public final class DebugColumn {
    private static final int MARGIN_TOP = 2;
    private static final int GROUP_SPACING = 9;

    private final Side side;
    private List<DebugGroup> previousGroups = new ArrayList<>();
    private List<DebugGroup> currentGroups = new ArrayList<>();
    private int heightSoFar;
    private int widest;
    /** Rectangles of the groups placed this frame, [x0, y0, x1, y1); only in measuring columns. */
    @Nullable
    private List<int[]> boxes;

    public DebugColumn(Side side) {
        this.side = side;
    }

    public void clear() {
        previousGroups = new ArrayList<>();
        currentGroups = new ArrayList<>();
    }

    public void newFrame() {
        previousGroups = currentGroups;
        currentGroups = new ArrayList<>();
        heightSoFar = MARGIN_TOP;
        widest = 0;
    }

    public boolean isFull(int maxHeight) {
        return heightSoFar >= maxHeight;
    }

    /** Draws the group below the previous ones; with a null {@code poseStack} only measures it. */
    public void add(DebugGroupContents contents, @Nullable PoseStack poseStack, Font font, int scaledScreenWidth) {
        int top = heightSoFar;
        int height = poseStack == null
                ? contents.height(font)
                : contents.render(poseStack, heightSoFar, font, side, scaledScreenWidth);
        int width = contents.width(font);
        widest = Math.max(widest, width);
        heightSoFar += height + GROUP_SPACING;
        currentGroups.add(contents.group());
        if (boxes != null) {
            int left = side == Side.LEFT ? DebugGroupContents.MARGIN : scaledScreenWidth - DebugGroupContents.MARGIN - width;
            // The background reaches one pixel past the text on every side.
            boxes.add(new int[] {left - 1, top - 1, left + width + 1, top + height + 1});
        }
    }

    /**
     * A column to measure a layout with: the same side and last frame's groups as {@code source},
     * which must already have started this frame.
     */
    public static DebugColumn measuring(DebugColumn source) {
        DebugColumn column = new DebugColumn(source.side);
        column.previousGroups = source.previousGroups;
        column.heightSoFar = MARGIN_TOP;
        column.boxes = new ArrayList<>();
        return column;
    }

    /** Whether a group placed in this measuring column overlaps the rectangle [x0, x1) x [y0, y1). */
    public boolean overlaps(int x0, int y0, int x1, int y1) {
        for (int[] box : boxes) {
            if (box[0] < x1 && x0 < box[2] && box[1] < y1 && y0 < box[3]) {
                return true;
            }
        }
        return false;
    }

    /** The bottom edge of the last group placed this frame. */
    public int getBottom() {
        return heightSoFar - GROUP_SPACING;
    }

    /** The widest group placed this frame. */
    public int getWidest() {
        return widest;
    }

    public List<DebugGroup> getPreviousGroups() {
        return previousGroups;
    }

    public int getHeightSoFar() {
        return heightSoFar;
    }

    public enum Side {
        LEFT,
        RIGHT
    }
}
