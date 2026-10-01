package io.github.brainage04.debughudbackport.debug;

import javax.annotation.Nullable;

public enum DebugScreenEntryStatus {
    /** Shown even while the debug overlay (F3) is closed. */
    ALWAYS_ON("alwaysOn"),
    /** Shown while the debug overlay (F3) is open. */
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
