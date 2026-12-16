/*
 * AngelEnchants - custom enchantments for Spigot / Paper
 * Copyright (c) 2026 AngelEnchants Team
 *
 * Licensed under the MIT License. See the LICENSE file in the project root.
 */

package com.angelenchants;

import java.util.Locale;

/** All custom enchantments provided by the plugin. */
public enum CustomEnchant {
    DRILL("drill", "drill", "DRILL_BOOK"),
    TELEPATHY("telepathy", "telepation", "TELEPATION_BOOK"),
    AUTO_SMELT("autosmelt", null, null),
    WOODCUTTER("woodcutter", "woodcutter", "WOODCUTTER_BOOK"),
    LIGHTNER("lightner", "lightner", "LIGHTNER_BOOK"),
    STEALER("stealer", "stealer", "STEALER_BOOK"),
    WISDOM("wisdom", "wisdom", "WISDOM_BOOK");

    private final String id;
    /** Id used by the old FusionEnchants plugin (for migrating existing items). */
    private final String legacyId;
    private final String legacyBookValue;

    CustomEnchant(String id, String legacyId, String legacyBookValue) {
        this.id = id;
        this.legacyId = legacyId;
        this.legacyBookValue = legacyBookValue;
    }

    public String getId() {
        return id;
    }

    public String getLegacyId() {
        return legacyId;
    }

    public String getLegacyBookValue() {
        return legacyBookValue;
    }

    private static String norm(String s) {
        return s.trim().toLowerCase(Locale.ROOT).replace("-", "").replace("_", "");
    }

    /** Finds an enchant by id, enum name or legacy FusionEnchants name. */
    public static CustomEnchant byId(String raw) {
        if (raw == null || raw.trim().isEmpty()) {
            return null;
        }
        String n = norm(raw);
        for (CustomEnchant ce : values()) {
            if (ce.id.equals(n)
                    || norm(ce.name()).equals(n)
                    || (ce.legacyId != null && ce.legacyId.equals(n))
                    || (ce.legacyBookValue != null && norm(ce.legacyBookValue).equals(n))) {
                return ce;
            }
        }
        return null;
    }
}
