package io.github.brainage04.debughudbackport.debug;

/** 26.4's {@code SoundBuffer.size()} and {@code isValid()}, added to 1.16.1's sound buffers by a mixin for the sound cache entry. */
public interface SoundBufferInfo {
    int debughudbackport$size();

    boolean debughudbackport$isValid();
}
