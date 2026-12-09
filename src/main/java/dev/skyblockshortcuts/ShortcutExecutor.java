package dev.skyblockshortcuts;

import dev.skyblockshortcuts.config.ShortcutEntry;
import net.minecraft.client.Minecraft;

/** Performs only explicit local actions or commands chosen in the editor. */
public final class ShortcutExecutor {
    private ShortcutExecutor() {
    }

    public static void execute(ShortcutEntry shortcut) {
        String action = shortcut.action == null ? "" : shortcut.action.trim();
        Minecraft client = Minecraft.getInstance();
        if (action.equalsIgnoreCase("open_editor")) {
            SkyBlockShortcutsClient.openEditor();
            return;
        }
        if (action.equalsIgnoreCase("close_screen")) {
            client.gui.setScreen(null);
            return;
        }
        if (!action.startsWith("/") || client.player == null || client.getConnection() == null) return;

        // Sending a command directly avoids putting it in normal chat. The server still validates it.
        client.getConnection().sendCommand(action.substring(1));
    }
}
