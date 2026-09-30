package io.github.brainage04.debughudbackport;

import io.github.brainage04.debughudbackport.debug.DebugScreenEntryList;
import io.github.brainage04.debughudbackport.debug.DebugScreenRenderer;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.Logger;

public final class DebugHudBackport implements ClientModInitializer {
    public static final String MOD_ID = "debughudbackport";
    public static final Logger LOGGER = LogManager.getLogger(MOD_ID);

    private static DebugScreenEntryList entries;
    private static DebugScreenRenderer renderer;

    @Override
    public void onInitializeClient() {
        entries = new DebugScreenEntryList(FabricLoader.getInstance().getConfigDir().resolve(MOD_ID + ".json"));
        renderer = new DebugScreenRenderer(Minecraft.getInstance(), entries);
        LOGGER.info("Debug screen backport initialised.");
    }

    public static DebugScreenEntryList entries() {
        return entries;
    }

    public static DebugScreenRenderer renderer() {
        return renderer;
    }
}
