package dev.skyblockshortcuts.locks;

import com.mojang.blaze3d.platform.InputConstants;
import dev.skyblockshortcuts.mixin.ContainerScreenAccessor;
import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.ui.ShortcutIconButton;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenKeyboardEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;

public final class LockControls {
    private static KeyMapping lockKey;
    private LockControls() {}

    public static void register(KeyMapping.Category category) {
        lockKey = KeyMappingHelper.registerKeyMapping(new KeyMapping("key.skyblockshortcuts.lock_slot", InputConstants.KEY_L, category));
        ItemLocks.load();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container)) return;
            var interaction = new ScreenInteraction(container);
            ScreenKeyboardEvents.allowKeyPress(screen).register((s, event) -> {
                if ((!ShortcutConfig.get().slotLockEnabled && !ShortcutConfig.get().slotSwapEnabled) || !lockKey.matches(event) || s.isInputCaptured()) return true;
                if (interaction.started < 0) {
                    Slot hovered = interaction.slotAtMouse();
                    interaction.started = ItemLocks.playerSlot(hovered);
                }
                return interaction.started < 0;
            });
            ScreenKeyboardEvents.allowKeyRelease(screen).register((s, event) -> {
                if (!lockKey.matches(event) || interaction.started < 0) return true;
                int first = interaction.started;
                interaction.started = -1;
                Slot target = interaction.slotAtMouse();
                int second = ItemLocks.playerSlot(target);
                if (second == first) ItemLocks.toggle(target);
                else if (second >= 0) ItemLocks.bind(first, second);
                return false;
            });
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                if (!event.hasShiftDown() || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return true;
                // When editing a free-position shortcut, it must win over a linked slot underneath.
                if (SkyBlockShortcutsClient.editing && ShortcutConfig.get().shortcutFreeLayout
                        && s.children().stream().anyMatch(child -> child instanceof ShortcutIconButton && child.isMouseOver(event.x(), event.y()))) return true;
                Slot hovered = interaction.slotAt(event.x(), event.y());
                int index = ItemLocks.playerSlot(hovered);
                Integer partner = ItemLocks.partner(index);
                if (partner == null) return true;
                // A shared hotbar slot has no unique destination. Consume the click so
                // vanilla quick-move cannot move the item to an unrelated inventory slot.
                if (ItemLocks.hasMultiplePartners(index)) return false;
                interaction.swap(index, partner);
                return false;
            });
            ScreenEvents.afterForeground(screen).register((s, graphics, mouseX, mouseY, tickDelta) -> interaction.render(graphics, mouseX, mouseY));
            ScreenEvents.remove(screen).register(s -> interaction.started = -1);
        });
    }

    private static final class ScreenInteraction {
        private final AbstractContainerScreen<?> screen;
        private int started = -1;
        ScreenInteraction(AbstractContainerScreen<?> screen) { this.screen = screen; }

        private Slot slotAtMouse() {
            Minecraft client = Minecraft.getInstance();
            return slotAt(client.mouseHandler.getScaledXPos(client.getWindow()), client.mouseHandler.getScaledYPos(client.getWindow()));
        }

        private Slot slotAt(double x, double y) {
            var pos = (ContainerScreenAccessor) screen;
            for (Slot slot : screen.getMenu().slots) {
                int sx = pos.skyblockshortcuts$getLeft() + slot.x, sy = pos.skyblockshortcuts$getTop() + slot.y;
                if (slot.isActive() && x >= sx && x < sx + 16 && y >= sy && y < sy + 16) return slot;
            }
            return null;
        }

        private void swap(int index, int partner) {
            Minecraft client = Minecraft.getInstance();
            AbstractContainerMenu menu = screen.getMenu();
            if (client.player == null || client.gameMode == null || client.player.containerMenu != menu || !menu.getCarried().isEmpty()
                    || ItemLocks.isLocked(index) || ItemLocks.isLocked(partner) || !(ItemLocks.isHotbar(index) ^ ItemLocks.isHotbar(partner))) {
                ItemLocks.message("lock.swap_blocked"); return;
            }
            int hotbar = ItemLocks.isHotbar(index) ? index : partner;
            int other = ItemLocks.isHotbar(index) ? partner : index;
            Slot hotSlot = null, otherSlot = null;
            int menuIndex = -1;
            for (int i = 0; i < menu.slots.size(); i++) {
                Slot candidate = menu.slots.get(i);
                int playerIndex = ItemLocks.playerSlot(candidate);
                if (playerIndex == hotbar) hotSlot = candidate;
                if (playerIndex == other) { otherSlot = candidate; menuIndex = i; }
            }
            if (hotSlot == null || otherSlot == null || !hotSlot.isActive() || !otherSlot.isActive()
                    || !hotSlot.mayPickup(client.player) || !otherSlot.mayPickup(client.player)
                    || (!hotSlot.getItem().isEmpty() && (!otherSlot.mayPlace(hotSlot.getItem()) || hotSlot.getItem().getCount() > otherSlot.getMaxStackSize(hotSlot.getItem())))
                    || (!otherSlot.getItem().isEmpty() && (!hotSlot.mayPlace(otherSlot.getItem()) || otherSlot.getItem().getCount() > hotSlot.getMaxStackSize(otherSlot.getItem())))) {
                ItemLocks.message("lock.swap_blocked"); return;
            }
            // One vanilla SWAP action: the server remains authoritative over the outcome.
            client.gameMode.handleContainerInput(menu.containerId, menuIndex, hotbar, ContainerInput.SWAP, client.player);
        }

        private void render(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
            var pos = (ContainerScreenAccessor) screen;
            for (Slot slot : screen.getMenu().slots) {
                int index = ItemLocks.playerSlot(slot);
                if (index < 0 || !slot.isActive()) continue;
                int x = pos.skyblockshortcuts$getLeft() + slot.x, y = pos.skyblockshortcuts$getTop() + slot.y;
                if (ItemLocks.isLocked(index)) {
                    renderLockIcon(graphics, x + 11, y + 1);
                } else if (ItemLocks.partner(index) != null) {
                    graphics.outline(x, y, 16, 16, SlotStates.pairColor(index, ItemLocks.partner(index)));
                }
                if (index == started) graphics.outline(x - 1, y - 1, 18, 18, 0xFFFFFF55);
            }
            if (started >= 0) {
                Slot target = slotAt(mouseX, mouseY);
                if (ItemLocks.playerSlot(target) >= 0) {
                    int x = pos.skyblockshortcuts$getLeft() + target.x, y = pos.skyblockshortcuts$getTop() + target.y;
                    graphics.outline(x - 1, y - 1, 18, 18, 0xFFFFFF55);
                }
            }
        }

        /** A 4x4 red pixel padlock in the upper-right corner of a 16x16 slot. */
        private void renderLockIcon(GuiGraphicsExtractor graphics, int x, int y) {
            graphics.fill(x + 1, y, x + 3, y + 1, 0xFFFF6868);
            graphics.fill(x, y + 1, x + 1, y + 2, 0xFFFF6868);
            graphics.fill(x + 3, y + 1, x + 4, y + 2, 0xFFFF6868);
            graphics.fill(x, y + 2, x + 4, y + 4, 0xFFE53C3C);
            graphics.fill(x + 2, y + 2, x + 3, y + 3, 0xFF5A1616);
        }
    }
}
