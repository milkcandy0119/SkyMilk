package dev.skyblockshortcuts.config;

/** A single inventory shortcut.  The icon accepts a normal item id or a SkyBlock item id. */
public final class ShortcutEntry {
    public String name = "New shortcut";
    public String icon = "minecraft:ender_pearl";
    public String action = "/warp hub";
    // Coordinates are relative to the inventory screen; null means not yet placed.
    public Integer freeX;
    public Integer freeY;
    public Double freeScale;

    public ShortcutEntry() {
    }

    public ShortcutEntry(ShortcutEntry other) {
        this(other.name, other.icon, other.action);
        this.freeX = other.freeX;
        this.freeY = other.freeY;
        this.freeScale = other.freeScale;
    }

    public ShortcutEntry(String name, String icon, String action) {
        this.name = name;
        this.icon = icon;
        this.action = action;
    }
}

