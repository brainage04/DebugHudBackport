package io.github.brainage04.debughudbackport.debug;

import com.mojang.blaze3d.vertex.PoseStack;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.gui.Font;
import org.jetbrains.annotations.Nullable;

public final class DebugColumn {

    private static final int BOX_MAX_Y_INDEX = 3;
    private static final int MARGIN_TOP = 2;
    private static final int GROUP_SPACING = 9;

    private final EnumSide side;
    private List<DebugGroup> previousGroups = new ArrayList<>();
    private List<DebugGroup> currentGroups = new ArrayList<>();
    private int heightSoFar;
    private int widest;
    @Nullable private List<int[]> boxes;

    public DebugColumn(final EnumSide side) {
        this.side = side;
    }

    public void clear() {
        this.previousGroups = new ArrayList<>();
        this.currentGroups = new ArrayList<>();
        this.heightSoFar = MARGIN_TOP;
        this.widest = 0;
        this.boxes = null;
    }

    public void newFrame() {
        this.previousGroups = this.currentGroups;
        this.currentGroups = new ArrayList<>();
        this.heightSoFar = MARGIN_TOP;
        this.widest = 0;
    }

    public boolean isFull(final int maxHeight) {
        return this.heightSoFar >= maxHeight;
    }

    public void add(
            final DebugGroupContents contents,
            @Nullable final PoseStack poseStack,
            final Font font,
            final int scaledScreenWidth) {
        final int top = this.heightSoFar;
        final int height =
                poseStack == null
                        ? contents.height(font)
                        : contents.render(
                                poseStack, this.heightSoFar, font, this.side, scaledScreenWidth);
        final int width = contents.width(font);
        this.widest = Math.max(this.widest, width);
        this.heightSoFar += height + GROUP_SPACING;
        this.currentGroups.add(contents.group());
        if (this.boxes != null) {
            final int left =
                    this.side == EnumSide.LEFT
                            ? DebugGroupContents.MARGIN
                            : scaledScreenWidth - DebugGroupContents.MARGIN - width;
            this.boxes.add(new int[] {left - 1, top - 1, left + width + 1, top + height + 1});
        }
    }

    public static DebugColumn measuring(final DebugColumn source) {
        final DebugColumn column = new DebugColumn(source.side);
        column.previousGroups = source.currentGroups;
        column.heightSoFar = MARGIN_TOP;
        column.boxes = new ArrayList<>();
        return column;
    }

    public boolean overlaps(final int x0, final int y0, final int x1, final int y1) {
        if (this.boxes == null) {
            return false;
        }
        for (int[] box : this.boxes) {
            if (box[0] < x1 && x0 < box[2] && box[1] < y1 && y0 < box[BOX_MAX_Y_INDEX]) {
                return true;
            }
        }
        return false;
    }

    public int getBottom() {
        return this.heightSoFar - GROUP_SPACING;
    }

    public int getWidest() {
        return this.widest;
    }

    public List<DebugGroup> getPreviousGroups() {
        return this.previousGroups;
    }

    public int getHeightSoFar() {
        return this.heightSoFar;
    }

    public enum EnumSide {
        LEFT,
        RIGHT
    }
}
