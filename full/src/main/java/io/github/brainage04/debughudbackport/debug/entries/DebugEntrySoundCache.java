package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.audio.SoundBuffer;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.SoundBufferInfo;
import java.util.concurrent.CompletableFuture;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** 26.4's sound cache line: how many decoded sounds are cached and their size in MiB. */
public final class DebugEntrySoundCache implements DebugScreenEntry {
    @Override
    public void display(
            DebugScreenDisplayer displayer,
            @Nullable Level serverOrClientLevel,
            @Nullable LevelChunk clientChunk,
            @Nullable LevelChunk serverChunk) {
        int count = 0;
        long size = 0;
        for (CompletableFuture<SoundBuffer> future : Minecraft.getInstance().getSoundManager().soundEngine.soundBuffers.cache.values()) {
            SoundBuffer buffer = future.getNow(null);
            if (buffer != null && ((SoundBufferInfo) buffer).debughudbackport$isValid()) {
                count++;
                size += ((SoundBufferInfo) buffer).debughudbackport$size();
            }
        }
        int totalCount = count;
        long megabytes = (long) Math.ceil(size / 1024.0 / 1024.0);
        displayer.addFactToGroup(DebugGroups.MISC, "Sound Cache", fact -> fact.value(totalCount)
                .text(" buffers, ")
                .value(megabytes)
                .text(" MiB"));
    }

    @Override
    public boolean isAllowed(boolean reducedDebugInfo) {
        return true;
    }
}
