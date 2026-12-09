package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.IconResolver;
import dev.skyblockshortcuts.ShortcutExecutor;
import dev.skyblockshortcuts.config.ShortcutEntry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;

/** A compact 20x20 icon button placed beside the vanilla inventory. */
public final class ShortcutIconButton extends AbstractWidget {
    private final ShortcutEntry entry;

    public ShortcutIconButton(int x, int y, ShortcutEntry entry) {
        super(x, y, 20, 20, Component.literal(entry.name));
        this.entry = entry;
        setTooltip(Tooltip.create(Component.literal(entry.name + "\n" + entry.action)));
    }

    @Override
    protected void extractWidgetRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        int color = isHoveredOrFocused() ? 0xD0606060 : 0xA0303030;
        graphics.fill(getX(), getY(), getX() + width, getY() + height, color);
        if (isHoveredOrFocused()) graphics.outline(getX(), getY(), width, height, 0xFFFFFFFF);
        ItemStack icon = IconResolver.resolve(entry.icon);
        graphics.item(icon, getX() + 2, getY() + 2);
    }

    @Override
    public void onClick(MouseButtonEvent mouseEvent, boolean doubleClick) {
        ShortcutExecutor.execute(entry);
    }

    @Override
    protected void updateWidgetNarration(NarrationElementOutput narration) {
        defaultButtonNarrationText(narration);
    }
}

