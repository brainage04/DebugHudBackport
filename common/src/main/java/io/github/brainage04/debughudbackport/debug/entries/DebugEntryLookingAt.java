package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroup;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.TextColor;
import net.minecraft.Util;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Registry;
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

/** The block or fluid under the crosshair (within 20 blocks): its state, or its tags. */
public abstract class DebugEntryLookingAt implements DebugScreenEntry {
    private static final double RANGE = 20.0;

    private final boolean fluids;

    private DebugEntryLookingAt(boolean fluids) {
        this.fluids = fluids;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        // The heading and the lines under it (the type, the properties, the tags) are one vanilla section.
        if (!displayer.vanillaShows(fluids ? Line.TARGETED_FLUID : Line.TARGETED_BLOCK)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        Entity camera = minecraft.getCameraEntity();
        Level level = minecraft.level;
        if (camera == null || level == null) {
            return;
        }
        HitResult hit = camera.pick(RANGE, 0.0F, fluids);
        if (hit.getType() != HitResult.Type.BLOCK) {
            return;
        }
        List<String> lines = new ArrayList<>();
        extractInfo(displayer, lines, level, ((BlockHitResult) hit).getBlockPos());
        if (!lines.isEmpty()) {
            displayer.addToGroup(group(), lines);
        }
    }

    protected abstract void extractInfo(DebugScreenDisplayer displayer, List<String> lines, Level level, BlockPos pos);

    protected final DebugGroup group() {
        return fluids ? DebugGroups.LOOKING_AT_FLUID : DebugGroups.LOOKING_AT_BLOCK;
    }

    static void addTagEntries(List<String> lines, Collection<ResourceLocation> tags) {
        for (ResourceLocation tag : tags) {
            lines.add("#" + tag);
        }
    }

    @SuppressWarnings({"rawtypes", "unchecked"})
    protected final void addStateInfo(DebugScreenDisplayer displayer, BlockPos pos, ResourceLocation type, StateHolder<?, ?> state) {
        DebugGroup group = group();
        displayer.addFactToGroup(group, "Coordinates", fact -> fact.value(pos.getX())
                .text(", ")
                .value(pos.getY())
                .text(", ")
                .value(pos.getZ()));
        displayer.addFactToGroup(group, "Type", fact -> fact.value(String.valueOf(type)));
        for (Map.Entry<Property<?>, Comparable<?>> entry : state.getValues().entrySet()) {
            Comparable<?> value = entry.getValue();
            String valueName = Util.getPropertyName((Property) entry.getKey(), value);
            displayer.addFactToGroup(group, entry.getKey().getName(), fact -> {
                if (Boolean.TRUE.equals(value)) {
                    fact.text(new TextComponent("true").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0x00FF00))));
                } else if (Boolean.FALSE.equals(value)) {
                    fact.text(new TextComponent("false").withStyle(Style.EMPTY.withColor(TextColor.fromRgb(0xFF0000))));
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
        protected void extractInfo(DebugScreenDisplayer displayer, List<String> lines, Level level, BlockPos pos) {
            BlockState state = level.getBlockState(pos);
            addStateInfo(displayer, pos, Registry.BLOCK.getKey(state.getBlock()), state);
        }
    }

    public static final class BlockTagInfo extends DebugEntryLookingAt {
        public BlockTagInfo() {
            super(false);
        }

        @Override
        protected void extractInfo(DebugScreenDisplayer displayer, List<String> lines, Level level, BlockPos pos) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                addTagEntries(lines, connection.getTags().getBlocks().getMatchingTags(level.getBlockState(pos).getBlock()));
            }
        }
    }

    public static final class FluidStateInfo extends DebugEntryLookingAt {
        public FluidStateInfo() {
            super(true);
        }

        @Override
        protected void extractInfo(DebugScreenDisplayer displayer, List<String> lines, Level level, BlockPos pos) {
            FluidState state = level.getFluidState(pos);
            addStateInfo(displayer, pos, Registry.FLUID.getKey(state.getType()), state);
        }
    }

    public static final class FluidTagInfo extends DebugEntryLookingAt {
        public FluidTagInfo() {
            super(true);
        }

        @Override
        protected void extractInfo(DebugScreenDisplayer displayer, List<String> lines, Level level, BlockPos pos) {
            ClientPacketListener connection = Minecraft.getInstance().getConnection();
            if (connection != null) {
                addTagEntries(lines, connection.getTags().getFluids().getMatchingTags(level.getFluidState(pos).getType()));
            }
        }
    }
}
