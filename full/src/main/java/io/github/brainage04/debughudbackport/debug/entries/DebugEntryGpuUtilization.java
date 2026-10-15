package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.GpuUtilization;
import javax.annotation.Nullable;
import net.minecraft.network.chat.TextComponent;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** 26.4's GPU utilization line: GPU time of a frame as a percentage of the frame's CPU time. */
public final class DebugEntryGpuUtilization implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        double utilization = GpuUtilization.get();
        displayer.addFactToGroup(DebugGroups.MISC, "GPU Utilization", fact -> {
            if (utilization > 100.0) {
                fact.text(new TextComponent("100%").withStyle(style -> style.withColor(TextColor.fromRgb(0xFF0000))));
            } else {
                fact.value((int) Math.round(utilization)).text("%");
            }
        });
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
