package io.github.brainage04.debughudbackport.debug;

import javax.annotation.Nullable;

public enum DebugScreenEntryStatus {
    ALWAYS_ON("alwaysOn"),
    IN_OVERLAY("inOverlay"),
    NEVER("never");

    private final String serializedName;

    DebugScreenEntryStatus(String serializedName) {
        this.serializedName = serializedName;
    }

    public String getSerializedName() {
        return serializedName;
    }

    @Nullable
    public static DebugScreenEntryStatus bySerializedName(String name) {
        for (DebugScreenEntryStatus status : values()) {
            if (status.serializedName.equals(name)) {
                return status;
            }
        }
        return null;
    }
}
