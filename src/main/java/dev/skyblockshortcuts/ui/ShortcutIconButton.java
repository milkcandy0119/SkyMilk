package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.IconResolver;
import dev.skyblockshortcuts.ShortcutExecutor;
import dev.skyblockshortcuts.config.ShortcutEntry;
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
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A compact 20x20 icon button placed beside the vanilla inventory. */
public final class ShortcutIconButton extends AbstractWidget {
    private final ShortcutEntry entry;
    private final int slot;
    private final Screen parent;

    public ShortcutIconButton(int x, int y, int slot, ShortcutEntry entry, Screen parent) {
        super(x, y, 20, 20, Component.literal(entry == null ? "Empty shortcut" : entry.name));
        this.entry = entry;
        this.slot = slot;
        this.parent = parent;
        setTooltip(Tooltip.create(Component.literal(entry == null ? "Left click to add" : entry.name + (SkyBlockShortcutsClient.editing ? " - left: edit, right: delete" : "\n" + entry.action))));
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int color = isHoveredOrFocused() ? 0xD0606060 : 0xA0303030;
        graphics.fill(getX(), getY(), getX() + width, getY() + height, color);
        if (isHoveredOrFocused()) graphics.outline(getX(), getY(), width, height, 0xFFFFFFFF);
        if (entry != null) graphics.item(IconResolver.resolve(entry.icon), getX() + 2, getY() + 2);
        else graphics.outline(getX(), getY(), width, height, 0xFFAAAAAA);
    }

    @Override
    public void onClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
        if (!SkyBlockShortcutsClient.editing) {
            if (entry != null) ShortcutExecutor.execute(entry);
        } else if (mouseEvent.button() == InputConstants.MOUSE_BUTTON_LEFT) {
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
    protected boolean isValidClickButton(MouseButtonInfo info) {
        return info.button() == InputConstants.MOUSE_BUTTON_LEFT || (SkyBlockShortcutsClient.editing && info.button() == InputConstants.MOUSE_BUTTON_RIGHT);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
        defaultButtonNarrationText(narration);
    }
}

