package com.example.dms_project_phase_3_real;

/**
 * Enumerates high-level Runescape item categories.
 * Stored as TEXT in the SQLite table.
 */
public enum ItemType {
    WEAPON,
    ARMOUR,
    CONSUMABLE,
    TOOL,
    RUNE,
    OTHER;

    /**
     * Safe parse from a string coming from the database.
     */
    public static ItemType fromDatabase(String value) {
        if (value == null || value.isBlank()) {
            return OTHER;
        }
        try {
            return ItemType.valueOf(value.toUpperCase());
        } catch (IllegalArgumentException ex) {
            return OTHER;
        }
    }
}
