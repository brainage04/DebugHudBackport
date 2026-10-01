package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugFact;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryDetailedMemory implements DebugScreenEntry {
    private final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        MemoryUsage heap = memoryBean.getHeapMemoryUsage();
        MemoryUsage nonHeap = memoryBean.getNonHeapMemoryUsage();
        displayer.addFactToGroup(DebugGroups.MEMORY, "Heap", fact -> describe(fact, heap));
        displayer.addFactToGroup(DebugGroups.MEMORY, "Non-heap", fact -> describe(fact, nonHeap));
    }

    private static void describe(DebugFact fact, MemoryUsage usage) {
        fact.text("i=")
                .formattedValue("%03d", DebugEntryMemory.bytesToMebibytes(usage.getInit()))
                .text("MiB u=")
                .formattedValue("%03d", DebugEntryMemory.bytesToMebibytes(usage.getUsed()))
                .text("MiB c=")
                .formattedValue("%03d", DebugEntryMemory.bytesToMebibytes(usage.getCommitted()))
                .text("MiB m=")
                .formattedValue("%03d", DebugEntryMemory.bytesToMebibytes(usage.getMax()))
                .text("MiB");
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
