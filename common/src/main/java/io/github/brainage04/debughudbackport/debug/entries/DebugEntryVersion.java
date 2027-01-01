package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import net.minecraft.SharedConstants;
import net.minecraft.client.ClientBrandRetriever;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryVersion implements IDebugScreenEntry {
    private final EnumInfoParity parity;

    public DebugEntryVersion(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        if (!displayer.vanillaShows(EnumLine.VERSION)) {
            return;
        }
        final Minecraft minecraft = Minecraft.getInstance();
        String versionType = "";
        if (this.parity == EnumInfoParity.VANILLA
                && !minecraft.showOnlyReducedInfo()
                && !"release".equalsIgnoreCase(minecraft.getVersionType())) {
            versionType = "/" + minecraft.getVersionType();
        }
        displayer.addPriorityLine(
                "Minecraft "
                        + SharedConstants.getCurrentVersion().getName()
                        + " ("
                        + minecraft.getLaunchedVersion()
                        + "/"
                        + ClientBrandRetriever.getClientModName()
                        + versionType
                        + ")");
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
