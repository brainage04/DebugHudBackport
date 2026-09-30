package io.github.brainage04.debughudbackport.debug;

import javax.annotation.Nullable;

public enum DebugScreenProfile {
    DEFAULT("default", "debug.options.profile.default"),
    PERFORMANCE("performance", "debug.options.profile.performance");

    private final String serializedName;
    private final String translationKey;

    DebugScreenProfile(String serializedName, String translationKey) {
        this.serializedName = serializedName;
        this.translationKey = translationKey;
    }

    public String getSerializedName() {
        return serializedName;
    }

    public String translationKey() {
        return translationKey;
    }

    @Nullable
    public static DebugScreenProfile bySerializedName(String name) {
        for (DebugScreenProfile profile : values()) {
            if (profile.serializedName.equals(name)) {
                return profile;
            }
        }
        return null;
    }
}
