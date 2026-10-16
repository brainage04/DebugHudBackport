package io.github.brainage04.debughudbackport.debug.entries;

import com.mojang.blaze3d.audio.Library;
import io.github.brainage04.debughudbackport.debug.DebugGroups;
import io.github.brainage04.debughudbackport.debug.DebugScreenDisplayer;
import io.github.brainage04.debughudbackport.debug.DebugScreenEntry;
import io.github.brainage04.debughudbackport.debug.InfoParity;
import io.github.brainage04.debughudbackport.debug.VanillaLines.Line;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.PostChain;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.chunk.LevelChunk;

/** Entries describing client sound and rendering state. */
public final class DebugEntryClientState {
    private DebugEntryClientState() {}

    public static final class SoundMood implements DebugScreenEntry {
        private final InfoParity parity;

        /** {@link InfoParity#VANILLA} shows the mood as a whole percentage, as 1.16.1's F3 does. */
        public SoundMood(InfoParity parity) {
            this.parity = parity;
        }

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            // One vanilla line, "Sounds: ... (Mood N%)", carries both facts.
            if (!displayer.vanillaShows(Line.SOUNDS)) {
                return;
            }
            Minecraft minecraft = Minecraft.getInstance();
            LocalPlayer player = minecraft.player;
            if (player == null) {
                return;
            }
            Library library = minecraft.getSoundManager().soundEngine.library;
            Library.ChannelPool staticChannels = library.staticChannels;
            Library.ChannelPool streamingChannels = library.streamingChannels;
            int staticUsed = staticChannels.getUsedCount();
            int staticMax = staticChannels.getMaxCount();
            int streamingUsed = streamingChannels.getUsedCount();
            int streamingMax = streamingChannels.getMaxCount();
            displayer.addFactToGroup(DebugGroups.MISC, "Sounds", fact -> fact.value(staticUsed)
                    .text("/")
                    .value(staticMax)
                    .text(" static + ")
                    .value(streamingUsed)
                    .text("/")
                    .value(streamingMax)
                    .text(" streaming"));
            float mood = player.getCurrentMood() * 100.0F;
            if (parity == InfoParity.MODERN) {
                displayer.addFactToGroup(DebugGroups.MISC, "Mood", fact -> fact.formattedValue("%.2f", mood).text("%"));
            } else {
                displayer.addFactToGroup(DebugGroups.MISC, "Mood", fact -> fact.value(Math.round(mood)).text("%"));
            }
        }
    }

    public static final class PostEffects implements DebugScreenEntry {
        private static final String POST_EFFECT_PREFIX = "shaders/post/";
        private static final String POST_EFFECT_SUFFIX = ".json";

        @Override
        public void display(
                DebugScreenDisplayer displayer,
                @Nullable Level serverOrClientLevel,
                @Nullable LevelChunk clientChunk,
                @Nullable LevelChunk serverChunk) {
            if (!displayer.vanillaShows(Line.SHADER)) {
                return;
            }
            PostChain effect = Minecraft.getInstance().gameRenderer.currentEffect();
            if (effect != null) {
                String name = effectId(effect.getName());
                displayer.addFactToGroup(DebugGroups.MISC, "Post Effects", fact -> fact.value(name));
            }
        }

        /** 1.16.1 names a post chain by its file, {@code ns:shaders/post/<id>.json}; 26.4 shows {@code ns:<id>}. */
        private static String effectId(String resourcePath) {
            int colon = resourcePath.indexOf(':');
            String namespace = colon < 0 ? "minecraft" : resourcePath.substring(0, colon);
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
