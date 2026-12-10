package io.github.brainage04.debughudbackport.debug.entries;

import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryPlayerSpeed implements IDebugScreenEntry {
    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        final Entity entity = Minecraft.getInstance().getCameraEntity();
        if (entity == null) {
            return;
        }
        final double dx = entity.getX() - entity.xo;
        final double dy = entity.getY() - entity.yo;
        final double dz = entity.getZ() - entity.zo;
        final double speed = Math.sqrt(dx * dx + dy * dy + dz * dz);
        displayer.addFactToGroup(
                DebugGroups.POSITION,
                "Speed",
                fact -> fact.formattedValue("%.3f", speed).text(" blocks/tick"));
    }
}
