package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryLookingAtEntityTags implements IDebugScreenEntry {
    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final Minecraft minecraft = Minecraft.getInstance();
        final Entity entity = minecraft.crosshairPickEntity;
        final ClientPacketListener connection = minecraft.getConnection();
        if (entity == null || connection == null) {
            return;
        }
        final List<String> lines = new ArrayList<>();
        DebugEntryLookingAt.addTagEntries(
                lines, connection.getTags().getEntityTypes().getMatchingTags(entity.getType()));
        if (!lines.isEmpty()) {
            displayer.addToGroup(DebugGroups.LOOKING_AT_ENTITY, lines);
        }
    }
}
