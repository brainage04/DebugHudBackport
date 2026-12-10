package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.GpuUtilization;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import net.minecraft.network.chat.TextColor;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryGpuUtilization implements IDebugScreenEntry {
    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final double utilization = GpuUtilization.get();
        displayer.addFactToGroup(
                DebugGroups.MISC,
                "GPU Utilization",
                fact -> {
                    if (utilization > 100.0) {
                        fact.text(
                                new TextComponent("100%")
                                        .withStyle(
                                                style ->
                                                        style.withColor(
                                                                TextColor.fromRgb(0xFF0000))));
                    } else {
                        fact.value((int) Math.round(utilization)).text("%");
                    }
                });
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
