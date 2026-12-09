package dev.skyblockshortcuts.config;

/** A single inventory shortcut.  The icon accepts a normal item id or a SkyBlock item id. */
public final class ShortcutEntry {
    public String name = "New shortcut";
    public String icon = "minecraft:ender_pearl";
    public String action = "/warp hub";

    public ShortcutEntry() {
    }

    public ShortcutEntry(String name, String icon, String action) {
        this.name = name;
        this.icon = icon;
        this.action = action;
    }
}

