package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.IconResolver;
import dev.skyblockshortcuts.ShortcutExecutor;
import dev.skyblockshortcuts.config.ShortcutEntry;
import dev.skyblockshortcuts.config.ShortcutLayout;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.input.MouseButtonInfo;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.ConfirmScreen;
import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.mixin.ContainerScreenAccessor;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A compact 20x20 icon button placed beside the vanilla inventory. */
public final class ShortcutIconButton extends AbstractWidget {
    private final ShortcutEntry entry;
    private final int slot;
    private final Screen parent;
    private double startX, startY;
    private int startLeft, startTop;
    private boolean dragging;

    int shortcutSlot() { return slot; }
    ShortcutEntry shortcutEntry() { return entry; }
    boolean isShortcutDragging() { return dragging && entry != null; }

    public ShortcutIconButton(int x, int y, int slot, ShortcutEntry entry, Screen parent) {
        super(x, y, buttonSize(entry), buttonSize(entry), Component.literal(entry == null ? "Empty shortcut" : entry.name));
        this.entry = entry;
        this.slot = slot;
        this.parent = parent;
        refreshTooltip();
    }

    private static int buttonSize(ShortcutEntry entry) {
        return entry != null && ShortcutConfig.get().isFreeLayout() ? ShortcutLayout.size(entry.freeScale) : 20;
    }

    public void refreshTooltip() {
        if (entry == null) {
            setTooltip(Tooltip.create(Component.translatable("skyblockshortcuts.tooltip.empty")));
            return;
        }
        if (SkyBlockShortcutsClient.editing && ShortcutConfig.get().isFreeLayout()) {
            setTooltip(Tooltip.create(Component.translatable("skyblockshortcuts.shortcut_layout.free_hint")));
            return;
        }
        String name = entry.name == null ? "" : entry.name;
        String action = entry.action == null ? "" : entry.action;
        String text = switch (ShortcutConfig.get().tooltipMode()) {
            case NAME -> name;
            case COMMAND -> action;
            case BOTH -> name.isBlank() ? action : action.isBlank() ? name : name + "\n" + action;
        };
        setTooltip(text.isBlank() ? null : Tooltip.create(Component.literal(text)));
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int color = isHoveredOrFocused() ? 0xD0606060 : 0xA0303030;
        graphics.fill(getX(), getY(), getX() + width, getY() + height, color);
        if (isHoveredOrFocused()) graphics.outline(getX(), getY(), width, height, 0xFFFFFFFF);
        if (entry != null) {
            graphics.pose().pushMatrix();
            graphics.pose().translate(getX(), getY());
            graphics.pose().scale(width / 20.0f);
            graphics.item(IconResolver.resolve(entry.icon), 2, 2);
            graphics.pose().popMatrix();
        } else graphics.outline(getX(), getY(), width, height, 0xFFAAAAAA);
        if (dragging && entry != null && !ShortcutConfig.get().isFreeLayout()) {
            graphics.nextStratum();
            graphics.fill(mouseX - 10, mouseY - 10, mouseX + 10, mouseY + 10, 0xB0606060);
            graphics.item(IconResolver.resolve(entry.icon), mouseX - 8, mouseY - 8);
        }
    }

    @Override
    public void onClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
        if (!SkyBlockShortcutsClient.editing) {
            if (entry != null) ShortcutExecutor.execute(entry);
        } else if (mouseEvent.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            startX = mouseEvent.x();
            startY = mouseEvent.y();
            startLeft = getX();
            startTop = getY();
            dragging = false;
        } else if (mouseEvent.button() == InputConstants.MOUSE_BUTTON_RIGHT && entry != null && ShortcutConfig.get().isFreeLayout()) {
            Minecraft.getInstance().gui.setScreen(new ShortcutEditorScreen(parent, slot));
        } else if (mouseEvent.button() == InputConstants.MOUSE_BUTTON_RIGHT && entry != null) {
            Minecraft client = Minecraft.getInstance();
            client.gui.setScreen(new ConfirmScreen(confirmed -> {
                if (confirmed) {
                    ShortcutConfig.get().set(slot, null);
                    ShortcutConfig.save();
                }
                client.gui.setScreen(parent);
            }, Component.literal("Delete shortcut?"), Component.literal(entry.name), Component.literal("Delete"), Component.literal("Cancel")));
        }
    }

    @Override
    protected void onDrag(MouseButtonEvent event, double dx, double dy) {
        if (!SkyBlockShortcutsClient.editing || entry == null || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;
        if (Math.hypot(event.x() - startX, event.y() - startY) >= 4) dragging = true;
        if (dragging && ShortcutConfig.get().isFreeLayout()) {
            setX(Math.max(0, Math.min(Math.max(0, parent.width - width), startLeft + (int)Math.round(event.x() - startX))));
            setY(Math.max(0, Math.min(Math.max(0, parent.height - height), startTop + (int)Math.round(event.y() - startY))));
        }
    }

    @Override
    public void onRelease(MouseButtonEvent event) {
        if (!SkyBlockShortcutsClient.editing || event.button() != InputConstants.MOUSE_BUTTON_LEFT) return;
        if (ShortcutConfig.get().isFreeLayout()) {
            if (dragging && entry != null) {
                var bounds = (ContainerScreenAccessor) parent;
                entry.freeX = getX() - bounds.skyblockshortcuts$getLeft();
                entry.freeY = getY() - bounds.skyblockshortcuts$getTop();
                ShortcutConfig.save();
            }
        } else if (dragging) {
            for (var child : parent.children()) {
                if (child instanceof ShortcutIconButton target && target.isMouseOver(event.x(), event.y())) {
                    if (target.slot != slot) {
                        ShortcutEntry other = ShortcutConfig.get().at(target.slot);
                        ShortcutConfig.get().set(target.slot, entry);
                        ShortcutConfig.get().set(slot, other);
                        ShortcutConfig.save();
                        Minecraft.getInstance().gui.setScreen(parent);
                    }
                    break;
                }
            }
        } else if (isMouseOver(event.x(), event.y())) {
            Minecraft.getInstance().gui.setScreen(new ShortcutEditorScreen(parent, slot));
        }
        dragging = false;
    }

    /** Called only by the inventory's scroll hook when this widget is under the cursor. */
    public boolean resizeFree(double amount) {
        if (!SkyBlockShortcutsClient.editing || !ShortcutConfig.get().isFreeLayout() || entry == null || dragging || amount == 0) return false;
        int oldSize = width;
        double next = Math.max(0.5, Math.min(3.0, Math.round((ShortcutLayout.scale(entry.freeScale) + Math.signum(amount) * 0.1) * 10.0) / 10.0));
        entry.freeScale = next;
        int size = ShortcutLayout.size(next);
        int x = getX() - (size - oldSize) / 2, y = getY() - (size - oldSize) / 2;
        setWidth(size); setHeight(size);
        setX(Math.max(0, Math.min(Math.max(0, parent.width - size), x)));
        setY(Math.max(0, Math.min(Math.max(0, parent.height - size), y)));
        var bounds = (ContainerScreenAccessor) parent;
        entry.freeX = getX() - bounds.skyblockshortcuts$getLeft();
        entry.freeY = getY() - bounds.skyblockshortcuts$getTop();
        ShortcutConfig.save();
        return true;
    }

    @Override
    protected boolean isValidClickButton(MouseButtonInfo info) {
        return info.button() == InputConstants.MOUSE_BUTTON_LEFT || (SkyBlockShortcutsClient.editing && info.button() == InputConstants.MOUSE_BUTTON_RIGHT);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
        defaultButtonNarrationText(narration);
    }
}

