package dev.skyblockshortcuts.ui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.skyblockshortcuts.IconResolver;
import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.config.ShortcutEntry;
import dev.skyblockshortcuts.config.ShortcutLayout;
import dev.skyblockshortcuts.mixin.ContainerScreenAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Keeps the original entry in place until a cross-page drop succeeds. */
public final class ShortcutPageDrag {
    private static Drag active;
    private record Drag(InventoryScreen screen, int sourcePage, int sourceSlot, ShortcutEntry entry, boolean sourceFree) {}
    private ShortcutPageDrag() {}

    public static boolean activeFor(InventoryScreen screen) { return active != null && active.screen() == screen; }
    public static void cancel() { active = null; }

    /** Returns true when the right click belongs to a shortcut drag. */
    public static boolean changePage(InventoryScreen screen, MouseButtonEvent event) {
        if (event.button() != InputConstants.MOUSE_BUTTON_RIGHT || !SkyBlockShortcutsClient.editing) return false;
        var config = ShortcutConfig.get();
        Drag drag = active;
        if (drag == null) {
            if (!(screen.getFocused() instanceof ShortcutIconButton button) || !button.isShortcutDragging()) return false;
            if (!screen.getMenu().getCarried().isEmpty()) return true;
            drag = new Drag(screen, config.page(), button.shortcutSlot(), button.shortcutEntry(), config.isFreeLayout());
        } else if (drag.screen() != screen) {
            cancel(); return false;
        }
        int oldCount = config.pageCount();
        var bounds = (ContainerScreenAccessor)screen;
        boolean next = event.x() >= bounds.skyblockshortcuts$getLeft() + bounds.skyblockshortcuts$getImageWidth() / 2.0;
        if (!(next ? config.nextPage(true) : config.previousPage())) return true;
        active = drag;
        if (config.pageCount() != oldCount) ShortcutConfig.save();
        Minecraft.getInstance().gui.setScreen(screen);
        return true;
    }

    /** Returns true for releases consumed by a cross-page drag. */
    public static boolean release(InventoryScreen screen, MouseButtonEvent event) {
        if (!activeFor(screen)) return false;
        if (event.button() == InputConstants.MOUSE_BUTTON_RIGHT) return true;
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return false;
        Drag drag = active;
        active = null;
        var config = ShortcutConfig.get();
        int targetSlot = -1, freeX = 0, freeY = 0;
        if (config.isFreeLayout()) {
            targetSlot = drag.sourcePage() == config.page() ? drag.sourceSlot() : config.firstAvailableSlot();
            if (targetSlot < 0) {
                if (Minecraft.getInstance().player != null) Minecraft.getInstance().player.sendOverlayMessage(Component.translatable("skyblockshortcuts.layout.full"));
            } else {
                int size = drag.sourceFree() ? ShortcutLayout.size(drag.entry().freeScale) : 20;
                int x = Math.max(0, Math.min(Math.max(0, screen.width - size), (int)event.x() - size / 2));
                int y = Math.max(0, Math.min(Math.max(0, screen.height - size), (int)event.y() - size / 2));
                var bounds = (ContainerScreenAccessor)screen;
                freeX = x - bounds.skyblockshortcuts$getLeft();
                freeY = y - bounds.skyblockshortcuts$getTop();
            }
        } else {
            for (var child : screen.children()) {
                if (child instanceof ShortcutIconButton button && button.isMouseOver(event.x(), event.y())) {
                    targetSlot = button.shortcutSlot(); break;
                }
            }
        }
        if (targetSlot >= 0 && config.moveFromPage(drag.sourcePage(), drag.sourceSlot(), targetSlot, freeX, freeY)) ShortcutConfig.save();
        Minecraft.getInstance().gui.setScreen(screen);
        return true;
    }

    public static void draw(InventoryScreen screen, GuiGraphicsExtractor g, int mouseX, int mouseY) {
        if (!activeFor(screen)) return;
        int size = active.sourceFree() ? ShortcutLayout.size(active.entry().freeScale) : 20;
        g.nextStratum();
        g.fill(mouseX - size / 2, mouseY - size / 2, mouseX - size / 2 + size, mouseY - size / 2 + size, 0xB0606060);
        g.pose().pushMatrix();
        g.pose().translate(mouseX - size / 2, mouseY - size / 2);
        g.pose().scale(size / 20.0f);
        g.item(IconResolver.resolve(active.entry().icon), 2, 2);
        g.pose().popMatrix();
    }
}
