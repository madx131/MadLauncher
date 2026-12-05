package com.madlauncher.platform

enum class OemFamily {
    STOCK,
    SAMSUNG,
    XIAOMI_HYPEROS,
    MIUI,
    OPPO_COLOROS,
    VIVO,
    ONEPLUS,
    HUAWEI,
    UNKNOWN,
    ;

    val displayName: String
        get() = when (this) {
            STOCK -> "Stock Android"
            SAMSUNG -> "Samsung One UI"
            XIAOMI_HYPEROS -> "Xiaomi HyperOS"
            MIUI -> "Xiaomi MIUI"
            OPPO_COLOROS -> "Oppo ColorOS"
            VIVO -> "Vivo OriginOS"
            ONEPLUS -> "OnePlus OxygenOS"
            HUAWEI -> "Huawei EMUI"
            UNKNOWN -> "Unknown ROM"
        }
}

enum class PlatformFeature {
    NOTIF_SHADE_MIRROR,
    NOTIF_BIDIRECTIONAL_SYNC,
    NOTIF_BADGES,
    QS_MIRROR,
    QS_TOGGLE_SYNC,
    NAV_SHORTCUT_OVERLAY,
    SYSTEM_SHADE_EXPAND,
    /** A person shortcut opens a chat. Nothing is sent until Send in the app. */
    SHORTCUT_MESSAGE,
    /** A person shortcut opens the Phone app with the number. */
    SHORTCUT_PHONE_CALL,
    /** Other apps have no public call API. A message shortcut can still open the chat. */
    SHORTCUT_OTHER_CALL,
}

enum class FeatureStatus {
    WORKING,
    DEGRADED,
    UNAVAILABLE,
    UNKNOWN,
    /** Catalog app / hardware is not on this device — not a MAD failure. */
    NOT_INSTALLED,
    ;

    val isUsable: Boolean
        get() = this == WORKING || this == DEGRADED || this == UNKNOWN

    /** Counts toward "limited / not working". Missing apps do not. */
    val isIssue: Boolean
        get() = this == DEGRADED || this == UNAVAILABLE || this == UNKNOWN
}
