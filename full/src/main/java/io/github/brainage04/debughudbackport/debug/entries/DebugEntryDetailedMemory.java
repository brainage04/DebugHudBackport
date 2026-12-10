package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugFact;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import java.lang.management.ManagementFactory;
import java.lang.management.MemoryMXBean;
import java.lang.management.MemoryUsage;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryDetailedMemory implements IDebugScreenEntry {
    private final MemoryMXBean memoryBean = ManagementFactory.getMemoryMXBean();

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final MemoryUsage heap = this.memoryBean.getHeapMemoryUsage();
        final MemoryUsage nonHeap = this.memoryBean.getNonHeapMemoryUsage();
        displayer.addFactToGroup(DebugGroups.MEMORY, "Heap", fact -> describe(fact, heap));
        displayer.addFactToGroup(DebugGroups.MEMORY, "Non-heap", fact -> describe(fact, nonHeap));
    }

    private static void describe(final DebugFact fact, final MemoryUsage usage) {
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
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
