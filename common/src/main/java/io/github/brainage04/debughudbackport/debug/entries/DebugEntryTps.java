package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.Connection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryTps implements IDebugScreenEntry {
    /** 1.16.1 has no tick rate manager; the target is always 20 TPS. */
    private static final String TARGET_MS_PER_TICK = "50.0";

    private final EnumInfoParity parity;

    public DebugEntryTps(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        // One vanilla line, "Integrated server @ N ms ticks, N tx, N rx", carries both facts.
        if (!displayer.vanillaShows(EnumLine.SERVER)) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        final IntegratedServer server = minecraft.getSingleplayerServer();
        final ClientPacketListener listener = minecraft.getConnection();
        if (listener == null || serverOrClientLevel == null || minecraft.player == null) {
            return;
        }

        final Connection connection = listener.getConnection();
        final float averageSentPackets = connection.getAverageSentPackets();
        final float averageReceivedPackets = connection.getAverageReceivedPackets();
        final String serverBrand = minecraft.player.getServerBrand();
        displayer.addFactToGroup(
                DebugGroups.MISC,
                "Server",
                fact -> {
                    if (server != null && this.parity == EnumInfoParity.MODERN) {
                        fact.value("Integrated")
                                .text(" @ ")
                                .formattedValue("%.1f", server.getAverageTickTime())
                                .text("/")
                                .value(TARGET_MS_PER_TICK)
                                .text(" ms");
                    } else if (server != null) {
                        // Vanilla: "Integrated server @ <ms> ms ticks", with no target.
                        fact.value("Integrated")
                                .text(" @ ")
                                .formattedValue("%.0f", server.getAverageTickTime())
                                .text(" ms ticks");
                    } else {
                        fact.text("\"").value(String.valueOf(serverBrand)).text("\"");
                    }
                });
        displayer.addFactToGroup(
                DebugGroups.MISC,
                "Packets",
                fact ->
                        fact.formattedValue("%.0f", averageSentPackets)
                                .text(" tx, ")
                                .formattedValue("%.0f", averageReceivedPackets)
                                .text(" rx"));
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
