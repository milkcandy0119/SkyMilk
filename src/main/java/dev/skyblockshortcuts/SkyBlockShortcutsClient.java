package dev.skyblockshortcuts;

import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.locks.LockControls;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;

import java.util.logging.Logger;

public final class SkyBlockShortcutsClient implements ClientModInitializer {
    public static final String MOD_ID = "skyblockshortcuts";
    public static final Logger LOGGER = Logger.getLogger("SkyBlock Shortcuts");
    private static KeyMapping openEditor;
    public static boolean editing;

    @Override
    public void onInitializeClient() {
        ShortcutConfig.load();
        SkyBlockItemCatalog.load();
        KeyMapping.Category category = KeyMapping.Category.register(Identifier.fromNamespaceAndPath(MOD_ID, "main"));
        LockControls.register(category);
        openEditor = KeyMappingHelper.registerKeyMapping(new KeyMapping(
                "key.skyblockshortcuts.open_editor",
                InputConstants.KEY_O,
                category
        ));

        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            while (openEditor.consumeClick()) {
                openEditor();
            }
        });
    }

    public static void openEditor() {
        Minecraft client = Minecraft.getInstance();
        if (client.gui.screen() instanceof InventoryScreen screen) {
            editing = !editing;
            client.gui.setScreen(screen);
        }
    }

    public static Component title() {
        return Component.literal("SkyBlock Command Shortcuts");
    }
}
