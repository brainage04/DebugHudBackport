package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.audio.SoundBuffer;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.ISoundBufferInfo;
import java.util.concurrent.CompletableFuture;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntrySoundCache implements IDebugScreenEntry {
    @Override
    public void display(
            final IDebugScreenDisplayer displayer,
            @Nullable final Level serverOrClientLevel,
            @Nullable final LevelChunk clientChunk,
            @Nullable final LevelChunk serverChunk) {
        int count = 0;
        long size = 0;
        for (CompletableFuture<SoundBuffer> future :
                Minecraft.getInstance().getSoundManager().soundEngine.soundBuffers.cache.values()) {
            if (future.isCompletedExceptionally() || future.isCancelled()) {
                continue;
            }
            final SoundBuffer buffer = future.getNow(null);
            if (buffer != null && ((ISoundBufferInfo) buffer).debughudbackport$isValid()) {
                count++;
                size += ((ISoundBufferInfo) buffer).debughudbackport$size();
            }
        }
        final int totalCount = count;
        final long megabytes = (long) Math.ceil(size / 1024.0 / 1024.0);
        displayer.addFactToGroup(
                DebugGroups.MISC,
                "Sound Cache",
                fact -> fact.value(totalCount).text(" buffers, ").value(megabytes).text(" MiB"));
    }

    @Override
    public boolean isAllowed(final boolean reducedDebugInfo) {
        return true;
    }
}
