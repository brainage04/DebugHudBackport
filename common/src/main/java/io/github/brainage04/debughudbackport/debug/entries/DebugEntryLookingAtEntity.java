package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import net.minecraft.client.Minecraft;
import net.minecraft.core.Registry;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryLookingAtEntity implements IDebugScreenEntry {
    private final EnumInfoParity parity;

    public DebugEntryLookingAtEntity(final EnumInfoParity parity) {
        this.parity = parity;
    }

    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        if (!displayer.vanillaShows(EnumLine.TARGETED_ENTITY)) {
            return;
        }
        final Entity entity = Minecraft.getInstance().crosshairPickEntity;
        if (entity == null) {
            return;
        }
        if (this.parity == EnumInfoParity.MODERN) {
            displayer.addFactToGroup(
                    DebugGroups.LOOKING_AT_ENTITY,
                    "Coordinates",
                    fact ->
                            fact.formattedValue("%.2f", entity.getX())
                                    .text(", ")
                                    .formattedValue("%.2f", entity.getY())
                                    .text(", ")
                                    .formattedValue("%.2f", entity.getZ()));
        }
        displayer.addFactToGroup(
                DebugGroups.LOOKING_AT_ENTITY,
                "Type",
                fact -> fact.value(String.valueOf(Registry.ENTITY_TYPE.getKey(entity.getType()))));
    }
}
