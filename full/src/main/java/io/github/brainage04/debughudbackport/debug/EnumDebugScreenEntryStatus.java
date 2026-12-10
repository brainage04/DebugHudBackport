package io.github.brainage04.debughudbackport.debug;

import org.jetbrains.annotations.Nullable;

public enum EnumDebugScreenEntryStatus {
    ALWAYS_ON("alwaysOn"),
    IN_OVERLAY("inOverlay"),
    NEVER("never");

    private final String serializedName;

    EnumDebugScreenEntryStatus(final String serializedName) {
        this.serializedName = serializedName;
    }

    public String getSerializedName() {
        return this.serializedName;
    }

    @Nullable
    public static EnumDebugScreenEntryStatus bySerializedName(final String name) {
        for (EnumDebugScreenEntryStatus status : values()) {
            if (status.serializedName.equals(name)) {
                return status;
            }
        }
        return null;
    }
}
