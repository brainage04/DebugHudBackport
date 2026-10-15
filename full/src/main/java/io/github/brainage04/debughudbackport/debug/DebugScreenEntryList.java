package io.github.brainage04.debughudbackport.debug;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import io.github.brainage04.debughudbackport.DebugHudBackport;
import java.io.IOException;
import java.io.Reader;
import java.io.Writer;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import javax.annotation.Nullable;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;

/**
 * Which entries are shown always, only with the overlay (F3) open, or never. Saved to the config
 * directory in 26.4's format: {@code {"profile": "default"}} while a built-in profile is unchanged,
 * otherwise {@code {"custom": {"minecraft:fps": "alwaysOn", ...}}}.
 */
public final class DebugScreenEntryList implements DebugEntrySelection {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final Map<ResourceLocation, DebugScreenEntryStatus> allStatuses = new HashMap<>();
    private final List<ResourceLocation> currentlyEnabled = new ArrayList<>();
    @Nullable
    private DebugScreenProfile profile;
    private long currentlyEnabledVersion;
    private boolean builtForOverlay;
    private boolean builtForReducedInfo;
    private boolean built;

    public DebugScreenEntryList(Path file) {
        this.file = file;
        load();
    }

    private void load() {
        if (!Files.isRegularFile(file)) {
            resetToProfile(DebugScreenProfile.DEFAULT);
            return;
        }
        try (Reader reader = Files.newBufferedReader(file, StandardCharsets.UTF_8)) {
            JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json != null && json.has("profile")) {
                DebugScreenProfile savedProfile = DebugScreenProfile.bySerializedName(json.get("profile").getAsString());
                if (savedProfile == null) {
                    throw new JsonParseException("Unknown debug profile " + json.get("profile"));
                }
                resetToProfile(savedProfile);
            } else if (json != null && json.has("custom")) {
                profile = null;
                allStatuses.clear();
                for (Map.Entry<String, JsonElement> entry : json.getAsJsonObject("custom").entrySet()) {
                    DebugScreenEntryStatus status = DebugScreenEntryStatus.bySerializedName(entry.getValue().getAsString());
                    if (status == null) {
                        throw new JsonParseException("Unknown status " + entry.getValue() + " for " + entry.getKey());
                    }
                    allStatuses.put(new ResourceLocation(entry.getKey()), status);
                }
            } else {
                resetToProfile(DebugScreenProfile.DEFAULT);
            }
        } catch (IOException | RuntimeException exception) {
            // RuntimeException covers malformed JSON (JsonParseException, IllegalStateException)
            // and invalid ids (ResourceLocationException).
            DebugHudBackport.LOGGER.error("Could not load debug profile {}; using the default profile", file, exception);
            resetToProfile(DebugScreenProfile.DEFAULT);
        }
    }

    public void save() {
        JsonObject json = new JsonObject();
        if (profile != null) {
            json.addProperty("profile", profile.getSerializedName());
        } else {
            JsonObject custom = new JsonObject();
            for (Map.Entry<ResourceLocation, DebugScreenEntryStatus> entry : allStatuses.entrySet()) {
                custom.addProperty(entry.getKey().toString(), entry.getValue().getSerializedName());
            }
            json.add("custom", custom);
        }
        try {
            Files.createDirectories(file.getParent());
            try (Writer writer = Files.newBufferedWriter(file, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
        } catch (IOException exception) {
            DebugHudBackport.LOGGER.error("Could not save debug profile {}", file, exception);
        }
    }

    private void resetToProfile(DebugScreenProfile newProfile) {
        profile = newProfile;
        allStatuses.clear();
        allStatuses.putAll(DebugScreenEntries.profile(newProfile));
        built = false;
    }

    public void loadProfile(DebugScreenProfile newProfile) {
        resetToProfile(newProfile);
    }

    public boolean isUsingProfile(DebugScreenProfile candidate) {
        return profile == candidate;
    }

    public DebugScreenEntryStatus getStatus(ResourceLocation id) {
        DebugScreenEntryStatus status = allStatuses.get(id);
        return status == null ? DebugScreenEntryStatus.NEVER : status;
    }

    public void setStatus(ResourceLocation id, DebugScreenEntryStatus status) {
        profile = null;
        allStatuses.put(id, status);
        built = false;
        save();
    }

    /**
     * 26.4's key toggle (F3+B, F3+G): with the overlay open an entry goes between In Overlay and
     * Off, with it closed between Always and Off. Returns whether the entry is now shown.
     */
    public boolean toggleStatus(ResourceLocation id) {
        DebugScreenEntryStatus status = allStatuses.get(id);
        boolean overlay = isOverlayVisible();
        if (status == DebugScreenEntryStatus.ALWAYS_ON || status == DebugScreenEntryStatus.IN_OVERLAY && overlay) {
            setStatus(id, DebugScreenEntryStatus.NEVER);
            return false;
        }
        if (status == DebugScreenEntryStatus.NEVER && overlay) {
            setStatus(id, DebugScreenEntryStatus.IN_OVERLAY);
        } else {
            setStatus(id, DebugScreenEntryStatus.ALWAYS_ON);
        }
        return true;
    }

    /** Whether the debug overlay (F3) is open. 1.16.1 keeps this in {@code Options.renderDebug}. */
    public boolean isOverlayVisible() {
        return Minecraft.getInstance().options.renderDebug;
    }

    public boolean isCurrentlyEnabled(ResourceLocation id) {
        refresh();
        return currentlyEnabled.contains(id);
    }

    @Override
    public List<ResourceLocation> getCurrentlyEnabled() {
        refresh();
        return Collections.unmodifiableList(currentlyEnabled);
    }

    @Override
    public long getCurrentlyEnabledVersion() {
        refresh();
        return currentlyEnabledVersion;
    }

    @Nullable
    @Override
    public DebugScreenEntry getEntry(ResourceLocation id) {
        return DebugScreenEntries.getEntry(id);
    }

    private void refresh() {
        boolean overlay = isOverlayVisible();
        boolean reducedInfo = Minecraft.getInstance().showOnlyReducedInfo();
        if (built && overlay == builtForOverlay && reducedInfo == builtForReducedInfo) {
            return;
        }
        currentlyEnabled.clear();
        for (Map.Entry<ResourceLocation, DebugScreenEntryStatus> entry : allStatuses.entrySet()) {
            DebugScreenEntryStatus status = entry.getValue();
            if (status == DebugScreenEntryStatus.ALWAYS_ON || overlay && status == DebugScreenEntryStatus.IN_OVERLAY) {
                DebugScreenEntry debugEntry = DebugScreenEntries.getEntry(entry.getKey());
                if (debugEntry != null && debugEntry.isAllowed(reducedInfo)) {
                    currentlyEnabled.add(entry.getKey());
                }
            }
        }
        Collections.sort(currentlyEnabled);
        currentlyEnabledVersion++;
        builtForOverlay = overlay;
        builtForReducedInfo = reducedInfo;
        built = true;
    }
}
