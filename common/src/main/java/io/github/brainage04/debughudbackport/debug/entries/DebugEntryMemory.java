package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import java.lang.management.GarbageCollectorMXBean;
import java.lang.management.ManagementFactory;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryMemory implements DebugScreenEntry {
    private final InfoParity parity;
    private final AllocationRateCalculator allocationRateCalculator = new AllocationRateCalculator();

    /** {@link InfoParity#VANILLA} leaves out the allocation rate, which 1.16.1's F3 does not show. */
    public DebugEntryMemory(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        long max = Runtime.getRuntime().maxMemory();
        long total = Runtime.getRuntime().totalMemory();
        long free = Runtime.getRuntime().freeMemory();
        long used = total - free;
        if (displayer.vanillaShows(Line.MEMORY)) {
            displayer.addFactToGroup(DebugGroups.MEMORY, "Used", fact -> fact.formattedValue("%2d", used * 100L / max)
                    .text("% ")
                    .formattedValue("%03d", bytesToMebibytes(used))
                    .text("/")
                    .formattedValue("%03d", bytesToMebibytes(max))
                    .text("MiB"));
        }
        if (parity == InfoParity.MODERN) {
            long allocationRate = allocationRateCalculator.bytesAllocatedPerSecond(used);
            displayer.addFactToGroup(DebugGroups.MEMORY, "Alloc rate", fact -> fact
                    .formattedValue("%03d", bytesToMebibytes(allocationRate))
                    .text("MiB/s"));
        }
        if (displayer.vanillaShows(Line.ALLOCATED)) {
            displayer.addFactToGroup(DebugGroups.MEMORY, "Allocated", fact -> fact.formattedValue("%2d", total * 100L / max)
                    .text("% ")
                    .formattedValue("%03d", bytesToMebibytes(total))
                    .text("MiB"));
        }
    }

    static long bytesToMebibytes(long bytes) {
        return bytes / 1024L / 1024L;
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }

    /** Heap growth per second between garbage collections, sampled every 500 ms. */
    private static final class AllocationRateCalculator {
        private static final int UPDATE_INTERVAL_MS = 500;
        private static final List<GarbageCollectorMXBean> GC_MBEANS = ManagementFactory.getGarbageCollectorMXBeans();

        private long lastTime;
        private long lastHeapUsage = -1L;
        private long lastGcCounts = -1L;
        private long lastRate;

        long bytesAllocatedPerSecond(long currentHeapUsage) {
            long time = System.currentTimeMillis();
            if (time - lastTime < UPDATE_INTERVAL_MS) {
                return lastRate;
            }
            long gcCounts = gcCounts();
            if (lastTime != 0L && gcCounts == lastGcCounts) {
                double multiplier = 1000.0 / (time - lastTime);
                lastRate = Math.round((currentHeapUsage - lastHeapUsage) * multiplier);
            }
            lastTime = time;
            lastHeapUsage = currentHeapUsage;
            lastGcCounts = gcCounts;
            return lastRate;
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
