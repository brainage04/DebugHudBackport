package io.github.brainage04.debughudbackport.debug;

import org.jetbrains.annotations.Nullable;

public enum EnumDebugScreenProfile {
    DEFAULT("default", "debug.options.profile.default"),
    PERFORMANCE("performance", "debug.options.profile.performance");

    private final String serializedName;
    private final String translationKey;

    EnumDebugScreenProfile(final String serializedName, final String translationKey) {
        this.serializedName = serializedName;
        this.translationKey = translationKey;
    }

    public String getSerializedName() {
        return this.serializedName;
    }

    public String translationKey() {
        return this.translationKey;
    }

    @Nullable
    public static EnumDebugScreenProfile bySerializedName(final String name) {
        for (EnumDebugScreenProfile profile : values()) {
            if (profile.serializedName.equals(name)) {
                return profile;
            }
        }
        return null;
    }
}
