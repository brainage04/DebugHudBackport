package io.github.brainage04.debughudbackport.mixin;

import com.mojang.blaze3d.audio.SoundBuffer;
import io.github.brainage04.debughudbackport.debug.ISoundBufferInfo;
import java.nio.ByteBuffer;
import javax.sound.sampled.AudioFormat;
import org.jetbrains.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Keeps the decoded size, which 1.16.1 drops once the data is uploaded to OpenAL. */
@Mixin(SoundBuffer.class)
public abstract class SoundBufferMixin implements ISoundBufferInfo {
    @Shadow @Nullable private ByteBuffer data;

    @Shadow private boolean hasAlBuffer;

    @Unique private int debughudbackport$size;

    @Inject(method = "<init>", at = @At("TAIL"))
    private void debughudbackport$recordSize(
            final ByteBuffer byteBuffer, final AudioFormat audioFormat, final CallbackInfo ci) {
        this.debughudbackport$size = byteBuffer.limit();
    }

    @Override
    public int debughudbackport$size() {
        return this.debughudbackport$size;
    }

    @Override
    public boolean debughudbackport$isValid() {
        return this.data != null || this.hasAlBuffer;
    }
}
