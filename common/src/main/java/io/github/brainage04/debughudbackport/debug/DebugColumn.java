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
        int height = poseStack == null
                ? contents.height(font)
                : contents.render(poseStack, heightSoFar, font, side, scaledScreenWidth);
        widest = Math.max(widest, contents.width(font));
        heightSoFar += height + GROUP_SPACING;
        currentGroups.add(contents.group());
    }

    /**
     * A column to measure a layout with: the same side and last frame's groups as {@code source},
     * which must already have started this frame.
     */
    public static DebugColumn measuring(DebugColumn source) {
        DebugColumn column = new DebugColumn(source.side);
        column.previousGroups = source.previousGroups;
        column.heightSoFar = MARGIN_TOP;
        return column;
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
