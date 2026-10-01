package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

public final class DebugEntryEntityRenderStats implements DebugScreenEntry {
    private final InfoParity parity;

    /** {@link InfoParity#VANILLA} adds 1.16.1's culled entity count ({@code B:} on its {@code E:} line). */
    public DebugEntryEntityRenderStats(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Minecraft minecraft = Minecraft.getInstance();
        ClientLevel level = minecraft.level;
        if (level == null) {
            return;
        }
        int rendered = minecraft.levelRenderer.renderedEntities;
        int total = level.getEntityCount();
        displayer.addFactToGroup(DebugGroups.MISC, "Entities", fact -> fact.value(rendered).text(" / ").value(total));
        if (parity == InfoParity.VANILLA) {
            int culled = minecraft.levelRenderer.culledEntities;
            displayer.addFactToGroup(DebugGroups.MISC, "Culled Entities", fact -> fact.value(culled));
        }
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
