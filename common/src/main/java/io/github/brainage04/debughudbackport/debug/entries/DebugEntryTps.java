package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.network.Connection;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryTps implements DebugScreenEntry {
    /** 1.16.1 has no tick rate manager; the target is always 20 TPS. */
    private static final String TARGET_MS_PER_TICK = "50.0";

    private final InfoParity parity;

    /** {@link InfoParity#VANILLA} rounds the tick time to whole milliseconds, as 1.16.1's F3 does. */
    public DebugEntryTps(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        // One vanilla line, "Integrated server @ N ms ticks, N tx, N rx", carries both facts.
        if (!displayer.vanillaShows(Line.SERVER)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        IntegratedServer server = minecraft.getSingleplayerServer();
        ClientPacketListener listener = minecraft.getConnection();
        if (listener == null || serverOrClientLevel == null || minecraft.player == null) {
            return;
        }

        Connection connection = listener.getConnection();
        float averageSentPackets = connection.getAverageSentPackets();
        float averageReceivedPackets = connection.getAverageReceivedPackets();
        String serverBrand = minecraft.player.getServerBrand();
        displayer.addFactToGroup(DebugGroups.MISC, "Server", fact -> {
            if (server != null && parity == InfoParity.MODERN) {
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
        displayer.addFactToGroup(DebugGroups.MISC, "Packets", fact -> fact.formattedValue("%.0f", averageSentPackets)
                .text(" tx, ")
                .formattedValue("%.0f", averageReceivedPackets)
                .text(" rx"));
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
