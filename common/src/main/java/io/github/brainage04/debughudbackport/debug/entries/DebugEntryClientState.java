package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.audio.Library;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.EnumInfoParity;
import io.github.brainage04.debughudbackport.debug.IDebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.IDebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.VanillaLines.EnumLine;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;
import org.jetbrains.annotations.Nullable;

public final class DebugEntryClientState {
    private DebugEntryClientState() {}

    public static final class SoundMood implements IDebugScreenEntry {
        private final EnumInfoParity parity;

        public SoundMood(final EnumInfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                final IDebugScreenDisplayer displayer,
                @Nullable final Level serverOrClientLevel,
                @Nullable final LevelChunk clientChunk,
                @Nullable final LevelChunk serverChunk) {
            // One vanilla line, "Sounds: ... (Mood N%)", carries both facts.
            if (!displayer.vanillaShows(EnumLine.SOUNDS)) {
                return;
            }
            final Minecraft minecraft = Minecraft.getInstance();
            final LocalPlayer player = minecraft.player;
            if (player == null) {
                return;
            }
            final Library library = minecraft.getSoundManager().soundEngine.library;
            final Library.ChannelPool staticChannels = library.staticChannels;
            final Library.ChannelPool streamingChannels = library.streamingChannels;
            final int staticUsed = staticChannels.getUsedCount();
            final int staticMax = staticChannels.getMaxCount();
            final int streamingUsed = streamingChannels.getUsedCount();
            final int streamingMax = streamingChannels.getMaxCount();
            displayer.addFactToGroup(
                    DebugGroups.MISC,
                    "Sounds",
                    fact ->
                            fact.value(staticUsed)
                                    .text("/")
                                    .value(staticMax)
                                    .text(" static + ")
                                    .value(streamingUsed)
                                    .text("/")
                                    .value(streamingMax)
                                    .text(" streaming"));
            final float mood = player.getCurrentMood() * 100.0F;
            if (this.parity == EnumInfoParity.MODERN) {
                displayer.addFactToGroup(
                        DebugGroups.MISC,
                        "Mood",
                        fact -> fact.formattedValue("%.2f", mood).text("%"));
            } else {
                displayer.addFactToGroup(
                        DebugGroups.MISC, "Mood", fact -> fact.value(Math.round(mood)).text("%"));
            }
        }
    }

    public static final class PostEffects implements IDebugScreenEntry {
        private static final String POST_EFFECT_PREFIX = "shaders/post/";
        private static final String POST_EFFECT_SUFFIX = ".json";

        @Override
        public void display(
                final IDebugScreenDisplayer displayer,
                @Nullable final Level serverOrClientLevel,
                @Nullable final LevelChunk clientChunk,
                @Nullable final LevelChunk serverChunk) {
            if (!displayer.vanillaShows(EnumLine.SHADER)) {
                return;
            }
            final PostChain effect = Minecraft.getInstance().gameRenderer.currentEffect();
            if (effect != null) {
                final String name = effectId(effect.getName());
                displayer.addFactToGroup(
                        DebugGroups.MISC, "Post Effects", fact -> fact.value(name));
            }
        }

        /**
         * 1.16.1 names a post chain by its file, {@code ns:shaders/post/<id>.json}; 26.4 shows
         * {@code ns:<id>}.
         */
        private static String effectId(final String resourcePath) {
            final int colon = resourcePath.indexOf(':');
            final String namespace = colon < 0 ? "minecraft" : resourcePath.substring(0, colon);
            String path = colon < 0 ? resourcePath : resourcePath.substring(colon + 1);
            if (path.startsWith(POST_EFFECT_PREFIX)) {
                path = path.substring(POST_EFFECT_PREFIX.length());
            }
            if (path.endsWith(POST_EFFECT_SUFFIX)) {
                path = path.substring(0, path.length() - POST_EFFECT_SUFFIX.length());
            }
            return namespace + ":" + path;
        }
    }
}
