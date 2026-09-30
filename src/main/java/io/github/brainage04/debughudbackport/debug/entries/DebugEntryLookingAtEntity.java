package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import java.util.ArrayList;
import java.util.List;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientPacketListener;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** The entity under the crosshair. */
public final class DebugEntryLookingAtEntity implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        Entity entity = Minecraft.getInstance().crosshairPickEntity;
        if (entity == null) {
            return;
        }
        displayer.addFactToGroup(DebugGroups.LOOKING_AT_ENTITY, "Coordinates", fact -> fact.formattedValue("%.2f", entity.getX())
                .text(", ")
                .formattedValue("%.2f", entity.getY())
                .text(", ")
                .formattedValue("%.2f", entity.getZ()));
        displayer.addFactToGroup(DebugGroups.LOOKING_AT_ENTITY, "Type", fact -> fact
                .value(String.valueOf(Registry.ENTITY_TYPE.getKey(entity.getType()))));
    }

    /** The entity type tags of the entity under the crosshair. */
    public static final class Tags implements DebugScreenEntry {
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
}
