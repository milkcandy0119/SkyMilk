package dev.skyblockshortcuts.config;

import java.util.ArrayList;
import java.util.List;

/** Layout conversion and size rules, independent of the Minecraft runtime. */
public final class ShortcutLayout {
    private ShortcutLayout() {}
    public static int gridX(int index) {
        int column = index / 8;
        return column < 2 ? -22 * (column + 1) : 178 + 22 * (column - 2);
    }
    public static int gridY(int index) { return index % 8 * 22; }
    public static double scale(Double value) {
        return value == null || !Double.isFinite(value) ? 1.0 : Math.max(0.5, Math.min(3.0, value));
    }
    public static int size(Double scale) { return (int)Math.round(20 * scale(scale)); }
    public static void toFree(List<ShortcutEntry> shortcuts) {
        for (int i = 0; i < Math.min(shortcuts.size(), 32); i++) {
            ShortcutEntry entry = shortcuts.get(i);
            if (entry == null) continue;
            entry.freeX = gridX(i);
            entry.freeY = gridY(i);
            entry.freeScale = 1.0;
        }
    }
    /** Returns null rather than discarding entries that do not fit. */
    public static List<ShortcutEntry> toFixed(List<ShortcutEntry> shortcuts) {
        List<ShortcutEntry> result = new ArrayList<>();
        for (ShortcutEntry entry : shortcuts) if (entry != null) result.add(entry);
        return result.size() > 32 ? null : result;
    }
}
