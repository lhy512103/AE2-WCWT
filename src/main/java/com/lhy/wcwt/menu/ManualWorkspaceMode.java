package com.lhy.wcwt.menu;

/** The workstations of the manual workspace. Sent and stored by ordinal. */
public enum ManualWorkspaceMode {
    CRAFTING,
    SMITHING,
    ANVIL,
    STONECUTTER;

    public static ManualWorkspaceMode fromOrdinal(int ordinal) {
        return ordinal >= 0 && ordinal < values().length ? values()[ordinal] : CRAFTING;
    }
}
