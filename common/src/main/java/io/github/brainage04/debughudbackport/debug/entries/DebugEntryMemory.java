package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryMemory implements IDebugScreenEntry {

    private static final long BYTES_PER_KIBIBYTE = 1024L;
    private static final long PERCENT = 100L;
    private final EnumInfoParity parity;
    private final AllocationRateCalculator allocationRateCalculator =
            new AllocationRateCalculator();

    public DebugEntryMemory(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final long max = Runtime.getRuntime().maxMemory();
        final long total = Runtime.getRuntime().totalMemory();
        final long free = Runtime.getRuntime().freeMemory();
        final long used = total - free;
        if (displayer.vanillaShows(EnumLine.MEMORY)) {
            displayer.addFactToGroup(
                    DebugGroups.MEMORY,
                    "Used",
                    fact ->
                            fact.formattedValue("%2d", used * PERCENT / max)
                                    .text("% ")
                                    .formattedValue("%03d", bytesToMebibytes(used))
                                    .text("/")
                                    .formattedValue("%03d", bytesToMebibytes(max))
                                    .text("MiB"));
        }
        if (this.parity == EnumInfoParity.MODERN) {
            final long allocationRate = this.allocationRateCalculator.bytesAllocatedPerSecond(used);
            displayer.addFactToGroup(
                    DebugGroups.MEMORY,
                    "Alloc rate",
                    fact ->
                            fact.formattedValue("%03d", bytesToMebibytes(allocationRate))
                                    .text("MiB/s"));
        }
        if (displayer.vanillaShows(EnumLine.ALLOCATED)) {
            displayer.addFactToGroup(
                    DebugGroups.MEMORY,
                    "Allocated",
                    fact ->
                            fact.formattedValue("%2d", total * PERCENT / max)
                                    .text("% ")
                                    .formattedValue("%03d", bytesToMebibytes(total))
                                    .text("MiB"));
        }
    }

    static long bytesToMebibytes(final long bytes) {
        return bytes / BYTES_PER_KIBIBYTE / BYTES_PER_KIBIBYTE;
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }

    private static final class AllocationRateCalculator {
        private static final int UPDATE_INTERVAL_MS = 500;
        private static final List<GarbageCollectorMXBean> GC_MBEANS =
                ManagementFactory.getGarbageCollectorMXBeans();

        private long lastTime;
        private long lastHeapUsage = -1L;
        private long lastGcCounts = -1L;
        private long lastRate;

        long bytesAllocatedPerSecond(final long currentHeapUsage) {
            final long time = System.currentTimeMillis();
            if (time - this.lastTime < UPDATE_INTERVAL_MS) {
                return this.lastRate;
            }
            final long gcCounts = gcCounts();
            if (this.lastTime != 0L && gcCounts == this.lastGcCounts) {
                final double multiplier = 1000.0 / (time - this.lastTime);
                this.lastRate = Math.round((currentHeapUsage - this.lastHeapUsage) * multiplier);
            }
            this.lastTime = time;
            this.lastHeapUsage = currentHeapUsage;
            this.lastGcCounts = gcCounts;
            return this.lastRate;
        }

        private static long gcCounts() {
            long total = 0L;
            for (GarbageCollectorMXBean bean : GC_MBEANS) {
                total += bean.getCollectionCount();
            }
            return total;
        }
    }
}
