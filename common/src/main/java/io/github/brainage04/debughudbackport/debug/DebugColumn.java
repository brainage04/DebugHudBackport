package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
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
    }

    public boolean isFull(int maxHeight) {
        return heightSoFar >= maxHeight;
    }

    public void add(DebugGroupContents contents, PoseStack poseStack, Font font, int scaledScreenWidth) {
        int height = contents.render(poseStack, heightSoFar, font, side, scaledScreenWidth);
        heightSoFar += height + GROUP_SPACING;
        currentGroups.add(contents.group());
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
