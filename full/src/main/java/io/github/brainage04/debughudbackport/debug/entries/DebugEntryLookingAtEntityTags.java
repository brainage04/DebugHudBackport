package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** The entity type tags of the entity under the crosshair. */
public final class DebugEntryLookingAtEntityTags implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Minecraft minecraft = Minecraft.getInstance();
        Entity entity = minecraft.crosshairPickEntity;
        ClientPacketListener connection = minecraft.getConnection();
        if (entity == null || connection == null) {
            return;
        }
        List<String> lines = new ArrayList<>();
        DebugEntryLookingAt.addTagEntries(lines, connection.getTags().getEntityTypes().getMatchingTags(entity.getType()));
        if (!lines.isEmpty()) {
            displayer.addToGroup(DebugGroups.LOOKING_AT_ENTITY, lines);
        }
    }
}
