package io.github.brainage04.debughudbackport.screen;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.mojang.blaze3d.vertex.PoseStack;
import io.github.brainage04.debughudbackport.DebugHudBackportClient;
import io.github.brainage04.debughudbackport.debug.DebugGuiScaleOption;
import io.github.brainage04.debughudbackport.debug.DebugOverlay;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntries;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntryList;
import io.github.brainage04.debughudbackport.debug.EnumDebugEntryCategory;
import io.github.brainage04.debughudbackport.debug.EnumDebugScreenEntryStatus;
import io.github.brainage04.debughudbackport.debug.EnumDebugScreenProfile;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.mixin.IKeyboardHandlerAccessor;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import net.minecraft.ChatFormatting;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiComponent;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.FormattedText;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TranslatableComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import org.jetbrains.annotations.Nullable;
import org.lwjgl.glfw.GLFW;
import org.lwjgl.opengl.GL11;

public final class DebugOptionsScreen extends Screen {

    private static final int OPAQUE_BLACK = 0xFF000000;
    private static final int SCROLLBAR_THUMB_COLOR = 0xFF808080;
    private static final int SCROLLBAR_THUMB_HIGHLIGHT_COLOR = 0xFFC0C0C0;
    private static final int ENABLED_TEXT_COLOR = 0xFFFFFF;
    private static final int INACTIVE_TEXT_COLOR = 0xA0A0A0;
    private static final float ALPHA_SCALE = 255.0F;
    private static final float CENTER_FACTOR = 0.5F;
    private static final int WIDGET_ROW_HEIGHT = 20;
    private static final int ALPHA_SHIFT = 24;
    private static final int SEARCH_WIDTH_DIVISOR = 3;
    private static final int FOOTER_GAP_COUNT = 3;
    private static final int LIST_PADDING = 4;
    private static final int NAME_TEXT_TOP_OFFSET = 5;
    private static final int HEADER_HEIGHT = 61;
    private static final int FOOTER_HEIGHT = 33;
    private static final int FOOTER_HEIGHT_TWO_ROWS = 57;
    private static final int ROW_WIDTH = 350;
    // Vanilla's own footer: LinearLayout.horizontal().spacing(4) and Done at width(60)
    // (26.3 DebugOptionsScreen.java:70, 76).
    private static final int FOOTER_GAP = 4;
    private static final int DONE_WIDTH = 60;
    private static final int PROFILE_BUTTON_PADDING = 12;
    // The caption is drawn in the player's language, 2 px inside each edge of its button. 87 leaves
    // the en_us
    // "GUI Scale: Auto" label (75 px) about 6 px each side. Longer captions scroll, as vanilla's do
    // (26.3
    // AbstractButton.java:39-41). .gridlines/check-labels.py fails if the en_us caption would
    // scroll.
    // At 87, 35 of 122 languages take a second footer row. Vanilla's 110 (26.3
    // DebugOptionsScreen.java:74) would
    // make it 85.
    private static final int GUI_SCALE_MIN_WIDTH = 87;
    private static final int WARNING_COLOR = 0xDF5050;
    private static final int TITLE_ROW_HEIGHT = 20;
    private static final int HEADER_SPACING = 8;
    private static final int LINE_HEIGHT = 9;
    private static final int SEPARATOR_LIGHT = 0x33FFFFFF;
    private static final int SEPARATOR_DARK = 0xBF000000;
    private static final int UNSELECTED_COLOR = 0xBABABA;
    private static final int OVERLAY_COLOR = 0xFFFF55;
    private static final int DISABLED_NAME_COLOR = 0x808080;
    private static final Component TITLE = new TranslatableComponent("debug.options.title");
    private static final Component WARNING = new TranslatableComponent("debug.options.warning");
    private static final Component SEARCH = new TranslatableComponent("debug.options.search");
    private static final Component NOT_ALLOWED_TOOLTIP =
            new TranslatableComponent("debug.options.notAllowed.tooltip");
    private static final Component GUI_SCALE = new TranslatableComponent("options.guiScale");
    private static final Component GUI_SCALE_TOOLTIP =
            new TranslatableComponent("options.debugGuiScale.tooltip");
    private static final int GUI_SCALE_TOOLTIP_WIDTH = 200;

    private final DebugScreenEntryList entries = DebugHudBackportClient.entries();
    private final List<Button> profileButtons = new ArrayList<>();
    private Button guiScaleButton;
    private OptionList optionList;
    private EditBox searchBox;
    private int headerTop;
    private int titleX;
    private int searchX;
    private int warningMidX;
    private List<FormattedText> warningLines = Collections.emptyList();
    @Nullable private Component pendingTooltip;

    public DebugOptionsScreen() {
        super(TITLE);
    }

    @Override
    protected void init() {
        this.profileButtons.clear();
        this.arrangeHeader();
        final String previousSearch = this.searchBox == null ? "" : this.searchBox.getValue();
        this.searchBox =
                new SearchBox(
                        this.font,
                        this.searchX,
                        this.headerTop,
                        ROW_WIDTH / SEARCH_WIDTH_DIVISOR,
                        TITLE_ROW_HEIGHT,
                        SEARCH);
        this.searchBox.setValue(previousSearch);

        // The footer sits on the rows' content column, so its buttons line up with the rows above
        // them.
        final int footerLeft = this.width / 2 - ROW_WIDTH / 2 + 2;
        final int footerWidth = contentWidth(ROW_WIDTH);
        // A profile button is never narrower than its own label: 1.16.1 draws a button label with
        // no scissor
        // (AbstractWidget.java:114), so a narrower button spills its label into the gap and over
        // its neighbour.
        int defaultWidth = this.profileButtonWidth(EnumDebugScreenProfile.DEFAULT);
        int performanceWidth = this.profileButtonWidth(EnumDebugScreenProfile.PERFORMANCE);
        int guiScaleWidth =
                footerWidth
                        - defaultWidth
                        - performanceWidth
                        - FOOTER_GAP * FOOTER_GAP_COUNT
                        - DONE_WIDTH;
        if (guiScaleWidth < GUI_SCALE_MIN_WIDTH) {
            // The caption gives way first, down to its floor, and scrolls whatever does not fit.
            final int shortfall = GUI_SCALE_MIN_WIDTH - guiScaleWidth;
            final int defaultSlack =
                    defaultWidth - this.profileLabelWidth(EnumDebugScreenProfile.DEFAULT);
            final int performanceSlack =
                    performanceWidth - this.profileLabelWidth(EnumDebugScreenProfile.PERFORMANCE);
            int fromDefault = Math.min(defaultSlack, shortfall / 2);
            final int fromPerformance = Math.min(performanceSlack, shortfall - fromDefault);
            fromDefault = Math.min(defaultSlack, shortfall - fromPerformance);
            defaultWidth -= fromDefault;
            performanceWidth -= fromPerformance;
            guiScaleWidth =
                    footerWidth
                            - defaultWidth
                            - performanceWidth
                            - FOOTER_GAP * FOOTER_GAP_COUNT
                            - DONE_WIDTH;
        }
        // The caption keeps its floor, so a language whose labels leave less than that takes a
        // second row:
        // the profiles above, the caption and Done below.
        final boolean twoRows = guiScaleWidth < GUI_SCALE_MIN_WIDTH;
        final int footerHeight = twoRows ? FOOTER_HEIGHT_TWO_ROWS : FOOTER_HEIGHT;
        if (twoRows) {
            defaultWidth = (footerWidth - FOOTER_GAP) / 2;
            performanceWidth = footerWidth - FOOTER_GAP - defaultWidth;
            guiScaleWidth = footerWidth - FOOTER_GAP - DONE_WIDTH;
        }

        this.optionList =
                new OptionList(
                        this.minecraft,
                        this.width,
                        this.height,
                        HEADER_HEIGHT,
                        this.height - footerHeight);
        this.optionList.updateSearch(previousSearch);
        this.searchBox.setResponder(this.optionList::updateSearch);
        this.addWidget(this.searchBox);
        this.children.add(this.optionList);

        final int y = this.height - footerHeight + 7;
        final int secondRowY = y + 20 + FOOTER_GAP;
        this.addProfileButton(EnumDebugScreenProfile.DEFAULT, footerLeft, y, defaultWidth);
        this.addProfileButton(
                EnumDebugScreenProfile.PERFORMANCE,
                footerLeft + defaultWidth + FOOTER_GAP,
                y,
                performanceWidth);
        final int captionX =
                twoRows
                        ? footerLeft
                        : footerLeft + defaultWidth + performanceWidth + FOOTER_GAP * 2;
        final int captionY = twoRows ? secondRowY : y;
        this.guiScaleButton =
                this.addButton(
                        new Button(
                                captionX,
                                captionY,
                                guiScaleWidth,
                                WIDGET_ROW_HEIGHT,
                                guiScaleMessage(),
                                button ->
                                        DebugOptionsScreen.this.cycleGuiScale(
                                                Screen.hasShiftDown())) {
                            /**
                             * Set while the vanilla button draws its background, so that it leaves
                             * the caption to {@link #renderScrollingString}.
                             */
                            private boolean drawingBackground;

                            @Override
                            public Component getMessage() {
                                return this.drawingBackground
                                        ? TextComponent.EMPTY
                                        : super.getMessage();
                            }

                            @Override
                            public void renderButton(
                                    final PoseStack poseStack,
                                    final int mouseX,
                                    final int mouseY,
                                    final float partialTick) {
                                this.drawingBackground = true;
                                try {
                                    super.renderButton(poseStack, mouseX, mouseY, partialTick);
                                } finally {
                                    this.drawingBackground = false;
                                }
                                DebugOptionsScreen.this.renderScrollingString(
                                        poseStack,
                                        this.x + 2,
                                        this.x + this.width - 2,
                                        this.y,
                                        this.height,
                                        this.getMessage(),
                                        (this.active ? ENABLED_TEXT_COLOR : INACTIVE_TEXT_COLOR)
                                                | Mth.ceil(this.alpha * ALPHA_SCALE)
                                                        << ALPHA_SHIFT);
                            }

                            @Override
                            public boolean mouseScrolled(
                                    final double mouseX, final double mouseY, final double delta) {
                                if (delta > 0.0) {
                                    DebugOptionsScreen.this.cycleGuiScale(true);
                                } else if (delta < 0.0) {
                                    DebugOptionsScreen.this.cycleGuiScale(false);
                                }
                                return true;
                            }
                        });
        this.addButton(
                new Button(
                        footerLeft + footerWidth - DONE_WIDTH,
                        twoRows ? secondRowY : y,
                        DONE_WIDTH,
                        WIDGET_ROW_HEIGHT,
                        CommonComponents.GUI_DONE,
                        button -> this.onClose()));
        this.setInitialFocus(this.searchBox);
    }

    /**
     * Places the header on the list's row column, so the title row and the warning share the rows'
     * left and right edges. The title row is the search box a third of the column wide, the title,
     * and the search box again, 8 pixels apart; the warning is centred in the same column.
     */
    private void arrangeHeader() {
        final int thirdOfRow = ROW_WIDTH / 3;
        final int titleWidth = this.font.width(TITLE);
        this.warningLines = this.font.split(WARNING, ROW_WIDTH);
        final int columnHeight =
                TITLE_ROW_HEIGHT + HEADER_SPACING + this.warningLines.size() * LINE_HEIGHT;
        // The same column the footer and the rows use, so all three share one left edge at every
        // width.
        final int columnWidth = contentWidth(ROW_WIDTH);
        final int columnLeft = this.width / 2 - ROW_WIDTH / 2 + 2;
        this.headerTop =
                Math.round(CENTER_FACTOR * (Math.max(HEADER_HEIGHT, columnHeight) - columnHeight));
        final int titleRowWidth =
                thirdOfRow + HEADER_SPACING + titleWidth + HEADER_SPACING + thirdOfRow;
        final int titleRowLeft = columnLeft + (columnWidth - titleRowWidth) / 2;
        this.titleX = titleRowLeft + thirdOfRow + HEADER_SPACING;
        this.searchX = this.titleX + titleWidth + HEADER_SPACING;
        this.warningMidX = columnLeft + columnWidth / 2;
    }

    private void cycleGuiScale(final boolean backwards) {
        DebugGuiScaleOption.set(DebugGuiScaleOption.cycle(backwards));
        minecraft.options.save();
        this.guiScaleButton.setMessage(guiScaleMessage());
    }

    private int profileLabelWidth(final EnumDebugScreenProfile profile) {
        return this.font.width(new TranslatableComponent(profile.translationKey()));
    }

    /** The label plus its padding, so the button never cuts the label it draws. */
    private int profileButtonWidth(final EnumDebugScreenProfile profile) {
        return this.profileLabelWidth(profile) + PROFILE_BUTTON_PADDING;
    }

    private void addProfileButton(
            final EnumDebugScreenProfile profile, final int x, final int y, final int buttonWidth) {
        final Button button =
                this.addButton(
                        new Button(
                                x,
                                y,
                                buttonWidth,
                                20,
                                new TranslatableComponent(profile.translationKey()),
                                pressed -> {
                                    this.entries.loadProfile(profile);
                                    this.entries.save();
                                    this.optionList.refreshEntries();
                                    for (Button profileButton : this.profileButtons) {
                                        profileButton.active = true;
                                    }
                                    pressed.active = false;
                                }));
        button.active = !this.entries.isUsingProfile(profile);
        this.profileButtons.add(button);
    }

    @Override
    public void tick() {
        this.searchBox.tick();
    }

    public void refreshRows() {
        this.optionList.refreshEntries();
    }

    @Override
    public void removed() {
        // F3 is usually released while this screen is open, and vanilla only clears its
        // "F3 combination handled" flag on an F3 release with no screen open. Left set, it would
        // swallow the next plain F3 press. If F3 is still held, the release clears it as usual.
        if (!InputConstants.isKeyDown(this.minecraft.getWindow().getWindow(), GLFW.GLFW_KEY_F3)) {
            ((IKeyboardHandlerAccessor) minecraft.keyboardHandler)
                    .debughudbackport$setHandledDebugKey(false);
        }
    }

    @Override
    public void render(
            final PoseStack poseStack,
            final int mouseX,
            final int mouseY,
            final float partialTick) {
        this.pendingTooltip = null;
        // As in 26.4, this screen draws the overlay itself, under its background, and the overlay
        // is left out of the usual place over the screen.
        DebugOverlay.render(poseStack);
        this.renderBackground(poseStack);
        this.optionList.render(poseStack, mouseX, mouseY, partialTick);

        // The title is a 9-pixel-high string centred (rounded up) in the 20-pixel title row.
        this.font.drawShadow(
                poseStack,
                TITLE,
                this.titleX,
                this.headerTop + Math.round(CENTER_FACTOR * (TITLE_ROW_HEIGHT - LINE_HEIGHT)),
                ENABLED_TEXT_COLOR);
        this.searchBox.render(poseStack, mouseX, mouseY, partialTick);
        int lineY = this.headerTop + TITLE_ROW_HEIGHT + HEADER_SPACING;
        for (FormattedText line : this.warningLines) {
            this.font.drawShadow(
                    poseStack,
                    line,
                    this.warningMidX - this.font.width(line) / 2,
                    lineY,
                    WARNING_COLOR);
            lineY += LINE_HEIGHT;
        }

        super.render(poseStack, mouseX, mouseY, partialTick);
        if (this.pendingTooltip != null) {
            this.renderTooltip(poseStack, this.pendingTooltip, mouseX, mouseY);
        } else if (this.guiScaleButton.isHovered()) {
            this.renderTooltip(
                    poseStack,
                    this.font.split(GUI_SCALE_TOOLTIP, GUI_SCALE_TOOLTIP_WIDTH),
                    mouseX,
                    mouseY);
        }
    }

    private static Component guiScaleMessage() {
        return new TranslatableComponent(
                "options.generic_value",
                GUI_SCALE,
                DebugGuiScaleOption.caption(DebugGuiScaleOption.get()));
    }

    private void renderScrollingString(
            final PoseStack poseStack,
            final int minX,
            final int maxX,
            final int buttonY,
            final int buttonHeight,
            final Component text,
            final int color) {
        final int textWidth = this.font.width(text);
        final float textY = buttonY + (buttonHeight - 8) / 2;
        final int available = maxX - minX;
        if (textWidth <= available) {
            this.font.drawShadow(poseStack, text, (minX + maxX) / 2 - textWidth / 2, textY, color);
            return;
        }
        final int overflow = textWidth - available;
        final double seconds = Util.getMillis() / 1000.0;
        final double period = Math.max(overflow * 0.5, 3.0);
        final double position =
                Math.sin(Math.PI / 2.0 * Math.cos(Math.PI * 2.0 * seconds / period)) / 2.0 + 0.5;
        final int offset = (int) Mth.lerp(position, 0.0, overflow);

        final Window window = this.minecraft.getWindow();
        final double scale = window.getGuiScale();
        final int scissorBottom =
                Mth.clamp(
                        (int) (window.getHeight() - (buttonY + buttonHeight) * scale),
                        0,
                        window.getHeight());
        GL11.glEnable(GL11.GL_SCISSOR_TEST);
        GL11.glScissor(
                (int) (minX * scale),
                scissorBottom,
                Math.max(0, (int) (available * scale)),
                Math.max(0, (int) (buttonHeight * scale)));
        this.font.drawShadow(poseStack, text, minX - offset, textY, color);
        GL11.glDisable(GL11.GL_SCISSOR_TEST);
    }

    private static Component colored(final String translationKey, final int rgb) {
        final MutableComponent component = new TranslatableComponent(translationKey);
        return component.withStyle(Style.EMPTY.withColor(TextColor.fromRgb(rgb)));
    }

    private static int contentWidth(final int rowWidth) {
        return rowWidth - LIST_PADDING;
    }

    private final class OptionList extends ContainerObjectSelectionList<AbstractOptionEntry> {
        private static final int ITEM_HEIGHT = 20;
        private static final int SCROLLBAR_WIDTH = 6;

        OptionList(
                final Minecraft minecraft,
                final int width,
                final int height,
                final int top,
                final int bottom) {
            super(minecraft, width, height, top, bottom, ITEM_HEIGHT);
        }

        @Override
        public int getRowWidth() {
            return ROW_WIDTH;
        }

        @Override
        protected int getScrollbarPosition() {
            return this.width / 2 - ROW_WIDTH / 2 + ROW_WIDTH + SCROLLBAR_WIDTH + 2;
        }

        /**
         * Like the vanilla list, minus its opaque dirt background, so the world and the debug
         * overlay stay visible behind the screen as in 26.4. Rows are clipped to the list area.
         */
        @Override
        public void render(
                final PoseStack poseStack,
                final int mouseX,
                final int mouseY,
                final float partialTick) {
            final Window window = this.minecraft.getWindow();
            final double scale = window.getGuiScale();
            // The list area is empty or inverted in very short windows; a negative size is a GL
            // error.
            final int scissorBottom =
                    Mth.clamp((int) (window.getHeight() - this.y1 * scale), 0, window.getHeight());
            final int scissorHeight =
                    Math.max(
                            0,
                            Math.min(
                                    (int) ((this.y1 - this.y0) * scale),
                                    window.getHeight() - scissorBottom));
            GL11.glEnable(GL11.GL_SCISSOR_TEST);
            GL11.glScissor(0, scissorBottom, window.getWidth(), scissorHeight);
            this.renderList(
                    poseStack,
                    this.getRowLeft(),
                    this.y0 + LIST_PADDING - (int) this.getScrollAmount(),
                    mouseX,
                    mouseY,
                    partialTick);
            GL11.glDisable(GL11.GL_SCISSOR_TEST);

            GuiComponent.fill(poseStack, 0, this.y0 - 2, this.width, this.y0 - 1, SEPARATOR_LIGHT);
            GuiComponent.fill(poseStack, 0, this.y0 - 1, this.width, this.y0, SEPARATOR_DARK);
            GuiComponent.fill(poseStack, 0, this.y1, this.width, this.y1 + 1, SEPARATOR_DARK);
            GuiComponent.fill(poseStack, 0, this.y1 + 1, this.width, this.y1 + 2, SEPARATOR_LIGHT);

            final int maxScroll = Math.max(0, this.getMaxPosition() - (this.y1 - this.y0 - 4));
            if (maxScroll > 0) {
                final int left = this.getScrollbarPosition();
                final int right = left + 6;
                final int thumbHeight =
                        Mth.clamp(
                                (this.y1 - this.y0)
                                        * (this.y1 - this.y0)
                                        / (this.getMaxPosition() + 4),
                                32,
                                this.y1 - this.y0 - 8);
                final int thumbTop =
                        Math.max(
                                this.y0,
                                (int) this.getScrollAmount()
                                                * (this.y1 - this.y0 - thumbHeight)
                                                / maxScroll
                                        + this.y0);
                GuiComponent.fill(poseStack, left, this.y0, right, this.y1, OPAQUE_BLACK);
                GuiComponent.fill(
                        poseStack,
                        left,
                        thumbTop,
                        right,
                        thumbTop + thumbHeight,
                        SCROLLBAR_THUMB_COLOR);
                GuiComponent.fill(
                        poseStack,
                        left,
                        thumbTop,
                        right - 1,
                        thumbTop + thumbHeight - 1,
                        SCROLLBAR_THUMB_HIGHLIGHT_COLOR);
            }
        }

        void refreshEntries() {
            for (AbstractOptionEntry entry : this.children()) {
                entry.refreshEntry();
            }
        }

        void updateSearch(final String value) {
            this.clearEntries();
            // The focused row is gone; Tab would otherwise resume on its hidden buttons.
            this.setFocused(null);
            EnumDebugEntryCategory currentCategory = null;
            for (EnumDebugEntryCategory category : EnumDebugEntryCategory.values()) {
                for (Map.Entry<ResourceLocation, IDebugScreenEntry> entry :
                        DebugScreenEntries.allEntries().entrySet()) {
                    if (entry.getValue().category() == category
                            && entry.getKey().getPath().contains(value)) {
                        if (category != currentCategory) {
                            this.addEntry(new CategoryEntry(category));
                            currentCategory = category;
                        }
                        this.addEntry(new OptionEntry(entry.getKey(), entry.getValue()));
                    }
                }
            }
            this.setScrollAmount(this.getScrollAmount());
        }
    }

    private abstract static class AbstractOptionEntry
            extends ContainerObjectSelectionList.Entry<AbstractOptionEntry> {
        abstract void refreshEntry();
    }

    /**
     * The category heading; like 26.4's FocusableTextWidget it takes keyboard focus. Focus is read
     * from the list and screen, which 1.16.1 updates on clicks without notifying the old child.
     */
    private final class CategoryEntry extends AbstractOptionEntry {
        private static final int PADDING = 4;

        private final Component label;

        CategoryEntry(final EnumDebugEntryCategory category) {
            this.label =
                    new TranslatableComponent(category.translationKey())
                            .withStyle(ChatFormatting.BOLD, ChatFormatting.UNDERLINE);
        }

        private boolean hasKeyboardFocus() {
            return DebugOptionsScreen.this.optionList.getFocused() == this
                    && DebugOptionsScreen.this.getFocused() == DebugOptionsScreen.this.optionList;
        }

        @Override
        public void render(
                final PoseStack poseStack,
                final int index,
                final int top,
                final int left,
                final int rowWidth,
                final int rowHeight,
                final int mouseX,
                final int mouseY,
                final boolean hovered,
                final float partialTick) {
            final Font font = DebugOptionsScreen.this.font;
            final int width = font.width(this.label) + PADDING * 2;
            final int height = 9 + PADDING * 2;
            final int x = left + contentWidth(rowWidth) / 2 - width / 2;
            final int y = top + rowHeight / 2 - height / 2;
            if (this.hasKeyboardFocus()) {
                GuiComponent.fill(poseStack, x + 1, y, x + width, y + height, OPAQUE_BLACK);
                GuiComponent.fill(poseStack, x, y, x + width, y + 1, 0xFFFFFFFF);
                GuiComponent.fill(poseStack, x, y + height - 1, x + width, y + height, 0xFFFFFFFF);
                GuiComponent.fill(poseStack, x, y, x + 1, y + height, 0xFFFFFFFF);
                GuiComponent.fill(poseStack, x + width - 1, y, x + width, y + height, 0xFFFFFFFF);
            }
            font.drawShadow(poseStack, this.label, x + PADDING, y + PADDING, ENABLED_TEXT_COLOR);
        }

        @Override
        public boolean changeFocus(final boolean forward) {
            // Take focus when arriving from elsewhere; pass it on when Tab is pressed on the
            // heading.
            return !this.hasKeyboardFocus();
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return Collections.emptyList();
        }

        @Override
        void refreshEntry() {}
    }

    private final class OptionEntry extends AbstractOptionEntry {
        private static final int BUTTON_WIDTH = 60;
        private static final int BUTTON_HEIGHT = 16;

        private final ResourceLocation id;
        private final String name;
        private final boolean allowed;
        private final Button always;
        private final Button overlay;
        private final Button never;
        private final List<Button> buttons;

        OptionEntry(final ResourceLocation id, final IDebugScreenEntry entry) {
            this.id = id;
            this.allowed = entry.isAllowed(DebugOptionsScreen.this.minecraft.showOnlyReducedInfo());
            this.name = this.allowed ? id.getPath() : ChatFormatting.ITALIC + id.getPath();
            this.always =
                    new CompactButton(
                            0,
                            0,
                            BUTTON_WIDTH,
                            BUTTON_HEIGHT,
                            colored("debug.entry.always", UNSELECTED_COLOR),
                            button -> this.setStatus(EnumDebugScreenEntryStatus.ALWAYS_ON));
            this.overlay =
                    new CompactButton(
                            0,
                            0,
                            BUTTON_WIDTH,
                            BUTTON_HEIGHT,
                            colored("debug.entry.overlay", UNSELECTED_COLOR),
                            button -> this.setStatus(EnumDebugScreenEntryStatus.IN_OVERLAY));
            this.never =
                    new CompactButton(
                            0,
                            0,
                            BUTTON_WIDTH,
                            BUTTON_HEIGHT,
                            colored("options.off", UNSELECTED_COLOR),
                            button -> this.setStatus(EnumDebugScreenEntryStatus.NEVER));
            this.buttons = Arrays.asList(this.never, this.overlay, this.always);
            this.refreshEntry();
        }

        private void setStatus(final EnumDebugScreenEntryStatus status) {
            DebugOptionsScreen.this.entries.setStatus(this.id, status);
            for (Button profileButton : DebugOptionsScreen.this.profileButtons) {
                profileButton.active = true;
            }
            this.refreshEntry();
        }

        @Override
        void refreshEntry() {
            final EnumDebugScreenEntryStatus status =
                    DebugOptionsScreen.this.entries.getStatus(this.id);
            this.update(
                    this.always,
                    status == EnumDebugScreenEntryStatus.ALWAYS_ON,
                    "debug.entry.always",
                    WARNING_COLOR);
            this.update(
                    this.overlay,
                    status == EnumDebugScreenEntryStatus.IN_OVERLAY,
                    "debug.entry.overlay",
                    OVERLAY_COLOR);
            this.update(
                    this.never,
                    status == EnumDebugScreenEntryStatus.NEVER,
                    "options.off",
                    ENABLED_TEXT_COLOR);
        }

        private void update(
                final Button button,
                final boolean selected,
                final String translationKey,
                final int selectedColor) {
            button.active = !selected;
            button.setMessage(colored(translationKey, selected ? selectedColor : UNSELECTED_COLOR));
        }

        @Override
        public void render(
                final PoseStack poseStack,
                final int index,
                final int top,
                final int left,
                final int rowWidth,
                final int rowHeight,
                final int mouseX,
                final int mouseY,
                final boolean hovered,
                final float partialTick) {
            final Font font = DebugOptionsScreen.this.font;
            font.drawShadow(
                    poseStack,
                    this.name,
                    left,
                    top + NAME_TEXT_TOP_OFFSET,
                    this.allowed ? ENABLED_TEXT_COLOR : DISABLED_NAME_COLOR);
            final int buttonsStartX = left + contentWidth(rowWidth) - BUTTON_WIDTH * 3;
            if (!this.allowed && hovered && mouseX < buttonsStartX) {
                DebugOptionsScreen.this.pendingTooltip = NOT_ALLOWED_TOOLTIP;
            }
            int x = buttonsStartX;
            for (Button button : this.buttons) {
                button.x = x;
                button.y = top;
                button.render(poseStack, mouseX, mouseY, partialTick);
                x += BUTTON_WIDTH;
            }
        }

        @Override
        public List<? extends GuiEventListener> children() {
            return this.buttons;
        }
    }
}
