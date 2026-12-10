package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.config.ShortcutConfig;
import com.mojang.blaze3d.platform.InputConstants;
import dev.skyblockshortcuts.hud.PetHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class HudLayoutScreen extends Screen {
    private final Screen parent;
    private boolean dragging;
    private int offsetX, offsetY;
    public HudLayoutScreen(Screen parent) { super(Component.translatable("skyblockshortcuts.layout.title")); this.parent = parent; }
    @Override protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(width / 2 - 50, height - 26, 100, 20).build());
    }
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (super.mouseClicked(event, twice)) return true;
        int x = PetHud.x(width), y = PetHud.y(height);
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && event.x() >= x - 2 && event.x() < x + PetHud.scaledWidth() && event.y() >= y - 2 && event.y() < y + PetHud.scaledHeight()) {
            dragging = true; offsetX = (int)event.x() - x; offsetY = (int)event.y() - y; return true;
        }
        return false;
    }
    @Override public void mouseMoved(double x, double y) {
        if (dragging) PetHud.move((int)x - offsetX, (int)y - offsetY, width, height);
        super.mouseMoved(x, y);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging) { PetHud.move((int)event.x() - offsetX, (int)event.y() - offsetY, width, height); return true; }
        return super.mouseDragged(event, dx, dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging && event.button() == InputConstants.MOUSE_BUTTON_LEFT) { PetHud.move((int)event.x() - offsetX, (int)event.y() - offsetY, width, height); dragging = false; ShortcutConfig.save(); return true; }
        return super.mouseReleased(event);
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        int left = PetHud.x(width), top = PetHud.y(height);
        if (vertical != 0 && x >= left - 2 && x < left + PetHud.scaledWidth() && y >= top - 2 && y < top + PetHud.scaledHeight()) {
            PetHud.resize(Math.signum(vertical), (int)x, (int)y, width, height);
            if (dragging) { offsetX = (int)x - PetHud.x(width); offsetY = (int)y - PetHud.y(height); }
            ShortcutConfig.save();
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    @Override public void onClose() { ShortcutConfig.save(); minecraft.gui.setScreen(parent); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        if (dragging) PetHud.move(x - offsetX, y - offsetY, width, height);
        g.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
        g.centeredText(font, Component.translatable("skyblockshortcuts.layout.help"), width / 2, 24, 0xFFCCCCCC);
        super.extractRenderState(g, x, y, delta);
        PetHud.draw(g, PetHud.x(width), PetHud.y(height), true);
    }
}
