package com.lhy.wcwt.menu;

/** A slot that only takes part in the menu while the area it belongs to is open. */
public interface WcwtActivatableSlot {
    void setWcwtActive(boolean active);
}
