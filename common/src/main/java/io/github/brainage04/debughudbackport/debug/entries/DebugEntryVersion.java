package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import javax.annotation.Nullable;
import net.minecraft.SharedConstants;
import net.minecraft.client.ClientBrandRetriever;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryVersion implements DebugScreenEntry {
    private final InfoParity parity;

    /**
     * {@link InfoParity#VANILLA} appends the launcher's version type when it is not
     * {@code release}, as 1.16.1's F3 does unless debug info is reduced.
     */
    public DebugEntryVersion(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        if (!displayer.vanillaShows(Line.VERSION)) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        String versionType = "";
        if (parity == InfoParity.VANILLA
                && !minecraft.showOnlyReducedInfo()
                && !"release".equalsIgnoreCase(minecraft.getVersionType())) {
            versionType = "/" + minecraft.getVersionType();
        }
        displayer.addPriorityLine("Minecraft "
                + SharedConstants.getCurrentVersion().getName()
                + " ("
                + minecraft.getLaunchedVersion()
                + "/"
                + ClientBrandRetriever.getClientModName()
                + versionType
                + ")");
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
