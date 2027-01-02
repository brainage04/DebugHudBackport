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
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import org.jetbrains.annotations.Nullable;

public final class DebugScreenEntryList implements IDebugEntrySelection {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();

    private final Path file;
    private final Map<ResourceLocation, EnumDebugScreenEntryStatus> allStatuses = new HashMap<>();
    private final List<ResourceLocation> currentlyEnabled = new ArrayList<>();
    @Nullable private EnumDebugScreenProfile profile;
    private long currentlyEnabledVersion;
    private boolean builtForOverlay;
    private boolean builtForReducedInfo;
    private boolean built;

    public DebugScreenEntryList(final Path file) {
        this.file = file;
        this.load();
    }

    private void load() {
        if (!Files.isRegularFile(this.file)) {
            this.resetToProfile(EnumDebugScreenProfile.DEFAULT);
            return;
        }
        try (Reader reader = Files.newBufferedReader(this.file, StandardCharsets.UTF_8)) {
            final JsonObject json = GSON.fromJson(reader, JsonObject.class);
            if (json != null && json.has("profile")) {
                final EnumDebugScreenProfile savedProfile =
                        EnumDebugScreenProfile.bySerializedName(readName(json.get("profile")));
                if (savedProfile == null) {
                    throw new JsonParseException("Unknown debug profile " + json.get("profile"));
                }
                this.resetToProfile(savedProfile);
            } else if (json != null && json.has("custom")) {
                this.profile = null;
                this.allStatuses.clear();
                for (Map.Entry<String, JsonElement> entry :
                        json.getAsJsonObject("custom").entrySet()) {
                    final EnumDebugScreenEntryStatus status =
                            EnumDebugScreenEntryStatus.bySerializedName(readName(entry.getValue()));
                    if (status == null) {
                        throw new JsonParseException(
                                "Unknown status " + entry.getValue() + " for " + entry.getKey());
                    }
                    this.allStatuses.put(new ResourceLocation(entry.getKey()), status);
                }
            } else {
                this.resetToProfile(EnumDebugScreenProfile.DEFAULT);
            }
        } catch (IOException | RuntimeException exception) {
            DebugHudBackport.LOGGER.error(
                    "Could not load debug profile {}; using the default profile",
                    this.file,
                    exception);
            this.resetToProfile(EnumDebugScreenProfile.DEFAULT);
        }
    }

    private static String readName(final JsonElement value) {
        // Gson also coerces a single-element array into a string.
        if (!value.isJsonPrimitive() || !value.getAsJsonPrimitive().isString()) {
            throw new JsonParseException("Expected a debug profile or status name");
        }
        return value.getAsString();
    }

    public void save() {
        final JsonObject json = new JsonObject();
        if (this.profile != null) {
            json.addProperty("profile", this.profile.getSerializedName());
        } else {
            final JsonObject custom = new JsonObject();
            for (Map.Entry<ResourceLocation, EnumDebugScreenEntryStatus> entry :
                    this.allStatuses.entrySet()) {
                custom.addProperty(entry.getKey().toString(), entry.getValue().getSerializedName());
            }
            json.add("custom", custom);
        }
        try {
            final Path parent = this.file.getParent();
            if (parent != null) {
                Files.createDirectories(parent);
            }
            try (Writer writer = Files.newBufferedWriter(this.file, StandardCharsets.UTF_8)) {
                GSON.toJson(json, writer);
            }
        } catch (IOException exception) {
            DebugHudBackport.LOGGER.error("Could not save debug profile {}", this.file, exception);
        }
    }

    private void resetToProfile(final EnumDebugScreenProfile newProfile) {
        this.profile = newProfile;
        this.allStatuses.clear();
        this.allStatuses.putAll(DebugScreenEntries.profile(newProfile));
        this.built = false;
    }

    public void loadProfile(final EnumDebugScreenProfile newProfile) {
        this.resetToProfile(newProfile);
    }

    public boolean isUsingProfile(final EnumDebugScreenProfile candidate) {
        return this.profile == candidate;
    }

    public EnumDebugScreenEntryStatus getStatus(final ResourceLocation id) {
        final EnumDebugScreenEntryStatus status = this.allStatuses.get(id);
        return status == null ? EnumDebugScreenEntryStatus.NEVER : status;
    }

    public void setStatus(final ResourceLocation id, final EnumDebugScreenEntryStatus status) {
        this.profile = null;
        this.allStatuses.put(id, status);
        this.built = false;
        this.save();
    }

    public boolean toggleStatus(final ResourceLocation id) {
        final EnumDebugScreenEntryStatus next =
                toggledStatus(this.getStatus(id), this.isOverlayVisible());
        this.setStatus(id, next);
        return next != EnumDebugScreenEntryStatus.NEVER;
    }

    static EnumDebugScreenEntryStatus toggledStatus(
            final EnumDebugScreenEntryStatus status, final boolean overlayVisible) {
        if (status == EnumDebugScreenEntryStatus.ALWAYS_ON
                || status == EnumDebugScreenEntryStatus.IN_OVERLAY && overlayVisible) {
            return EnumDebugScreenEntryStatus.NEVER;
        }
        if (status == EnumDebugScreenEntryStatus.NEVER && overlayVisible) {
            return EnumDebugScreenEntryStatus.IN_OVERLAY;
        }
        return EnumDebugScreenEntryStatus.ALWAYS_ON;
    }

    public boolean isOverlayVisible() {
        return Minecraft.getInstance().options.renderDebug;
    }

    public boolean isCurrentlyEnabled(final ResourceLocation id) {
        this.refresh();
        return this.currentlyEnabled.contains(id);
    }

    @Override
    public List<ResourceLocation> getCurrentlyEnabled() {
        this.refresh();
        return Collections.unmodifiableList(this.currentlyEnabled);
    }

    @Override
    public long getCurrentlyEnabledVersion() {
        this.refresh();
        return this.currentlyEnabledVersion;
    }

    @Nullable
    @Override
    public IDebugScreenEntry getEntry(final ResourceLocation id) {
        return DebugScreenEntries.getEntry(id);
    }

    private void refresh() {
        final boolean overlay = this.isOverlayVisible();
        final boolean reducedInfo = Minecraft.getInstance().showOnlyReducedInfo();
        if (this.built
                && overlay == this.builtForOverlay
                && reducedInfo == this.builtForReducedInfo) {
            return;
        }
        this.currentlyEnabled.clear();
        for (Map.Entry<ResourceLocation, EnumDebugScreenEntryStatus> entry :
                this.allStatuses.entrySet()) {
            final EnumDebugScreenEntryStatus status = entry.getValue();
            if (status == EnumDebugScreenEntryStatus.ALWAYS_ON
                    || overlay && status == EnumDebugScreenEntryStatus.IN_OVERLAY) {
                final IDebugScreenEntry debugEntry = DebugScreenEntries.getEntry(entry.getKey());
                if (debugEntry != null && debugEntry.isAllowed(reducedInfo)) {
                    this.currentlyEnabled.add(entry.getKey());
                }
            }
        }
        Collections.sort(this.currentlyEnabled);
        this.currentlyEnabledVersion++;
        this.builtForOverlay = overlay;
        this.builtForReducedInfo = reducedInfo;
        this.built = true;
    }
}
