package dev.skyblockshortcuts.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.config.ShortcutEntry;
import dev.skyblockshortcuts.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;

/** Handles empty-background creation only on the player inventory screen. */
public final class FreeShortcutControls {
    private FreeShortcutControls() {}
    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(client -> {
            if (!(client.gui.screen() instanceof InventoryScreen screen) || !SkyBlockShortcutsClient.editing) ShortcutPageDrag.cancel();
        });
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof InventoryScreen inventory)) { ShortcutPageDrag.cancel(); return; }
            ScreenEvents.afterExtract(screen).register((s, graphics, mouseX, mouseY, tickDelta) -> ShortcutPageDrag.draw(inventory, graphics, mouseX, mouseY));
            ScreenMouseEvents.allowMouseRelease(screen).register((s, event) -> !ShortcutPageDrag.release(inventory, event));
            ScreenMouseEvents.allowMouseDrag(screen).register((s, event, dx, dy) -> !ShortcutPageDrag.activeFor(inventory));
            ScreenMouseEvents.allowMouseScroll(screen).register((s, x, y, horizontal, vertical) -> {
                if (!SkyBlockShortcutsClient.editing || !ShortcutConfig.get().shortcutsEnabled || !ShortcutConfig.get().isFreeLayout()) return true;
                var button = s.children().stream().filter(ShortcutIconButton.class::isInstance).map(ShortcutIconButton.class::cast)
                        .filter(candidate -> candidate.isMouseOver(x, y)).findFirst().orElse(null);
                return button == null || !button.resizeFree(vertical);
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                var config = ShortcutConfig.get();
                if (ShortcutPageDrag.changePage(inventory, event)) return false;
                if (ShortcutPageDrag.activeFor(inventory)) return false;
                if (!config.shortcutsEnabled || !config.isFreeLayout() || !SkyBlockShortcutsClient.editing) return true;
                if (screen.getChildAt(event.x(), event.y()).orElse(null) instanceof ShortcutPageControl) return true;
                if (event.button() == InputConstants.MOUSE_BUTTON_LEFT || event.button() == InputConstants.MOUSE_BUTTON_RIGHT) {
                    // In edit mode, let the user pick up our shortcut even when another widget overlaps it.
                    var button = screen.children().stream().filter(ShortcutIconButton.class::isInstance).map(ShortcutIconButton.class::cast)
                            .filter(candidate -> candidate.isMouseOver(event.x(), event.y())).findFirst().orElse(null);
                    if (button != null && screen.getChildAt(event.x(), event.y()).orElse(null) != button && button.mouseClicked(event, false)) {
                        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) { screen.setFocused(button); screen.setDragging(true); }
                        return false;
                    }
                }
                if (event.button() != InputConstants.MOUSE_BUTTON_RIGHT || !inventory.getMenu().getCarried().isEmpty()) return true;
                var bounds = (ContainerScreenAccessor) inventory;
                int left = bounds.skyblockshortcuts$getLeft(), top = bounds.skyblockshortcuts$getTop();
                // Never turn clicks on the real inventory or registered UI widgets into new shortcuts.
                if (event.x() >= left && event.x() < left + bounds.skyblockshortcuts$getImageWidth()
                        && event.y() >= top && event.y() < top + bounds.skyblockshortcuts$getImageHeight()) return true;
                if (screen.children().stream().anyMatch(child -> child.isMouseOver(event.x(), event.y()))) return true;
                int slot = config.firstAvailableSlot();
                if (slot < 0) {
                    if (client.player != null) client.player.sendOverlayMessage(Component.translatable("skyblockshortcuts.layout.full"));
                    return false;
                }
                int x = Math.max(0, Math.min(Math.max(0, width - 20), (int)event.x() - 10));
                int y = Math.max(0, Math.min(Math.max(0, height - 20), (int)event.y() - 10));
                ShortcutEntry entry = new ShortcutEntry();
                entry.freeX = x - left;
                entry.freeY = y - top;
                entry.freeScale = 1.0;
                config.set(slot, entry);
                ShortcutConfig.save();
                client.gui.setScreen(screen);
                return false;
            });
        });
    }
}
