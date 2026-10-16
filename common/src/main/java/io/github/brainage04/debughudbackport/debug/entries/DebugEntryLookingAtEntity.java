package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** The entity under the crosshair. */
public final class DebugEntryLookingAtEntity implements DebugScreenEntry {
    private final InfoParity parity;

    /** {@link InfoParity#VANILLA} leaves out the entity's coordinates; 1.16.1's F3 shows only its type. */
    public DebugEntryLookingAtEntity(InfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        if (!displayer.vanillaShows(Line.TARGETED_ENTITY)) {
            return;
        }
        Entity entity = Minecraft.getInstance().crosshairPickEntity;
        if (entity == null) {
            return;
        }
        if (parity == InfoParity.MODERN) {
            displayer.addFactToGroup(DebugGroups.LOOKING_AT_ENTITY, "Coordinates", fact -> fact.formattedValue("%.2f", entity.getX())
                    .text(", ")
                    .formattedValue("%.2f", entity.getY())
                    .text(", ")
                    .formattedValue("%.2f", entity.getZ()));
        }
        displayer.addFactToGroup(DebugGroups.LOOKING_AT_ENTITY, "Type", fact -> fact
                .value(String.valueOf(Registry.ENTITY_TYPE.getKey(entity.getType()))));
    }
}
