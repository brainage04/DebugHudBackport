package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroup;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateHolder;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.level.chunk.LevelChunk;
import net.minecraft.world.level.material.FluidState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import org.jetbrains.annotations.Nullable;

public abstract class DebugEntryLookingAt implements IDebugScreenEntry {

    private static final int TRUE_COLOR = 0x00FF00;
    private static final int FALSE_COLOR = 0xFF0000;
    private static final double RANGE = 20.0;

    private final boolean fluids;

    private DebugEntryLookingAt(final boolean fluids) {
        this.fluids = fluids;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        // The heading and the lines under it (the type, the properties, the tags) are one vanilla
        // section.
        if (!displayer.vanillaShows(
                this.fluids ? EnumLine.TARGETED_FLUID : EnumLine.TARGETED_BLOCK)) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        final Entity camera = minecraft.getCameraEntity();
        final Level level = minecraft.level;
        if (camera == null || level == null) {
            return;
        }
        final HitResult hit = camera.pick(RANGE, 0.0F, this.fluids);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        final List<String> lines = new ArrayList<>();
        this.extractInfo(displayer, lines, level, ((BlockHitResult) hit).getBlockPos());
        if (!lines.isEmpty()) {
            displayer.addToGroup(this.group(), lines);
        }
    }

    protected abstract void extractInfo(
            IDebugScreenDisplayer displayer, List<String> lines, Level level, BlockPos pos);

    protected final DebugGroup group() {
        return this.fluids ? DebugGroups.LOOKING_AT_FLUID : DebugGroups.LOOKING_AT_BLOCK;
    }

    static void addTagEntries(final List<String> lines, final Collection<ResourceLocation> tags) {
        for (ResourceLocation tag : tags) {
            lines.add("#" + tag);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    protected final void addStateInfo(
            final IDebugScreenDisplayer displayer,
            final BlockPos pos,
            final ResourceLocation type,
            final StateHolder<?, ?> state) {
        final DebugGroup group = this.group();
        displayer.addFactToGroup(
                group,
                "Coordinates",
                fact ->
                        fact.value(pos.getX())
                                .text(", ")
                                .value(pos.getY())
                                .text(", ")
                                .value(pos.getZ()));
        displayer.addFactToGroup(group, "Type", fact -> fact.value(String.valueOf(type)));
        for (Map.Entry<Property<?>, Comparable<?>> entry : state.getValues().entrySet()) {
            final Comparable<?> value = entry.getValue();
            final String valueName = Util.getPropertyName((Property) entry.getKey(), value);
            displayer.addFactToGroup(
                    group,
                    entry.getKey().getName(),
                    fact -> {
                        if (Boolean.TRUE.equals(value)) {
                            fact.text(
                                    new TextComponent("true")
                                            .withStyle(
                                                    Style.EMPTY.withColor(
                                                            TextColor.fromRgb(TRUE_COLOR))));
                        } else if (Boolean.FALSE.equals(value)) {
                            fact.text(
                                    new TextComponent("false")
                                            .withStyle(
                                                    Style.EMPTY.withColor(
                                                            TextColor.fromRgb(FALSE_COLOR))));
                        } else {
                            fact.value(valueName);
                        }
                    });
        }
    }

    public static final class BlockStateInfo extends DebugEntryLookingAt {
        public BlockStateInfo() {
            super(false);
        }

        @Override
        protected void extractInfo(
                final IDebugScreenDisplayer displayer,
                final List<String> lines,
                final Level level,
                final BlockPos pos) {
            final BlockState state = level.getBlockState(pos);
            this.addStateInfo(displayer, pos, Registry.BLOCK.getKey(state.getBlock()), state);
        }
    }

    public static final class BlockTagInfo extends DebugEntryLookingAt {
        public BlockTagInfo() {
            super(false);
        }

        @Override
        protected void extractInfo(
                final IDebugScreenDisplayer displayer,
                final List<String> lines,
                final Level level,
                final BlockPos pos) {
            final ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                addTagEntries(
                        lines,
                        connection
                                .getTags()
                                .getBlocks()
                                .getMatchingTags(level.getBlockState(pos).getBlock()));
            }
        }
    }

    public static final class FluidStateInfo extends DebugEntryLookingAt {
        public FluidStateInfo() {
            super(true);
        }

        @Override
        protected void extractInfo(
                final IDebugScreenDisplayer displayer,
                final List<String> lines,
                final Level level,
                final BlockPos pos) {
            final FluidState state = level.getFluidState(pos);
            this.addStateInfo(displayer, pos, Registry.FLUID.getKey(state.getType()), state);
        }
    }

    public static final class FluidTagInfo extends DebugEntryLookingAt {
        public FluidTagInfo() {
            super(true);
        }

        @Override
        protected void extractInfo(
                final IDebugScreenDisplayer displayer,
                final List<String> lines,
                final Level level,
                final BlockPos pos) {
            final ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                addTagEntries(
                        lines,
                        connection
                                .getTags()
                                .getFluids()
                                .getMatchingTags(level.getFluidState(pos).getType()));
            }
        }
    }
}
