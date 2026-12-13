package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.narration.NarrationElementOutput;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

/** Two small arrows and a page number within the width of the shortcut grid. */
public final class ShortcutPageControl extends AbstractWidget {
    private final InventoryScreen parent;

    public ShortcutPageControl(int x, int y, InventoryScreen parent) {
        super(x, y, 42, 16, Component.translatable("skyblockshortcuts.pages.label"));
        this.parent = parent;
    }

    @Override protected void extractWidgetRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float delta) {
        var config = ShortcutConfig.get();
        int x = getX(), y = getY();
        boolean previous = config.page() > 0;
        boolean next = config.page() + 1 < config.pageCount() || (SkyBlockShortcutsClient.editing && config.pageCount() < ShortcutConfig.MAX_PAGES);
        g.fill(x, y, x + width, y + height, 0xD0202020);
        g.outline(x, y, 14, height, 0xFF777777);
        g.outline(x + 28, y, 14, height, 0xFF777777);
        var font = Minecraft.getInstance().font;
        g.centeredText(font, "<", x + 7, y + 4, previous ? 0xFFFFFFFF : 0xFF666666);
        g.centeredText(font, Integer.toString(config.page() + 1), x + 21, y + 4, 0xFFFFFFFF);
        g.centeredText(font, ">", x + 35, y + 4, next ? 0xFFFFFFFF : 0xFF666666);
    }

    @Override public void onClick(MouseButtonEvent event, boolean twice) {
        var config = ShortcutConfig.get();
        int relativeX = (int)event.x() - getX();
        int oldCount = config.pageCount();
        boolean changed = relativeX < 14 ? config.previousPage()
                : relativeX >= 28 && config.nextPage(SkyBlockShortcutsClient.editing);
        if (!changed) return;
        if (config.pageCount() != oldCount) ShortcutConfig.save();
        Minecraft.getInstance().gui.setScreen(parent);
    }

    @Override protected void updateWidgetNarration(NarrationElementOutput narration) {
        defaultButtonNarrationText(narration);
    }
}
