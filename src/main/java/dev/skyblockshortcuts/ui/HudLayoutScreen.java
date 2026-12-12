package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.config.ShortcutConfig;
import com.mojang.blaze3d.platform.InputConstants;
import dev.skyblockshortcuts.hud.PetHud;
import dev.skyblockshortcuts.hud.MiningHud;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class HudLayoutScreen extends Screen {
    private final Screen parent;
    private int dragging;
    private int offsetX, offsetY;
    public HudLayoutScreen(Screen parent) { super(Component.translatable("skyblockshortcuts.layout.title")); this.parent = parent; }
    @Override protected void init() {
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(width / 2 - 50, height - 26, 100, 20).build());
    }
    @Override public boolean mouseClicked(MouseButtonEvent event, boolean twice) {
        if (super.mouseClicked(event, twice)) return true;
        int x = MiningHud.x(width), y = MiningHud.y(height);
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && event.x() >= x - 2 && event.x() < x + MiningHud.scaledWidth() && event.y() >= y - 2 && event.y() < y + MiningHud.scaledHeight()) {
            dragging = 2; offsetX = (int)event.x() - x; offsetY = (int)event.y() - y; return true;
        }
        x = PetHud.x(width); y = PetHud.y(height);
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && event.x() >= x - 2 && event.x() < x + PetHud.scaledWidth() && event.y() >= y - 2 && event.y() < y + PetHud.scaledHeight()) {
            dragging = 1; offsetX = (int)event.x() - x; offsetY = (int)event.y() - y; return true;
        }
        return false;
    }
    @Override public void mouseMoved(double x, double y) {
        moveDragged((int)x, (int)y);
        super.mouseMoved(x, y);
    }
    @Override public boolean mouseDragged(MouseButtonEvent event, double dx, double dy) {
        if (dragging != 0) { moveDragged((int)event.x(), (int)event.y()); return true; }
        return super.mouseDragged(event, dx, dy);
    }
    @Override public boolean mouseReleased(MouseButtonEvent event) {
        if (dragging != 0 && event.button() == InputConstants.MOUSE_BUTTON_LEFT) { moveDragged((int)event.x(), (int)event.y()); dragging = 0; ShortcutConfig.save(); return true; }
        return super.mouseReleased(event);
    }
    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        int miningX = MiningHud.x(width), miningY = MiningHud.y(height);
        if (vertical != 0 && x >= miningX - 2 && x < miningX + MiningHud.scaledWidth() && y >= miningY - 2 && y < miningY + MiningHud.scaledHeight()) {
            MiningHud.resize(Math.signum(vertical), (int)x, (int)y, width, height);
            if (dragging == 2) { offsetX = (int)x - MiningHud.x(width); offsetY = (int)y - MiningHud.y(height); }
            ShortcutConfig.save(); return true;
        }
        int left = PetHud.x(width), top = PetHud.y(height);
        if (vertical != 0 && x >= left - 2 && x < left + PetHud.scaledWidth() && y >= top - 2 && y < top + PetHud.scaledHeight()) {
            PetHud.resize(Math.signum(vertical), (int)x, (int)y, width, height);
            if (dragging == 1) { offsetX = (int)x - PetHud.x(width); offsetY = (int)y - PetHud.y(height); }
            ShortcutConfig.save();
            return true;
        }
        return super.mouseScrolled(x, y, horizontal, vertical);
    }
    @Override public void onClose() { ShortcutConfig.save(); minecraft.gui.setScreen(parent); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        moveDragged(x, y);
        g.centeredText(font, title, width / 2, 12, 0xFFFFFFFF);
        g.centeredText(font, Component.translatable("skyblockshortcuts.layout.help"), width / 2, 24, 0xFFCCCCCC);
        super.extractRenderState(g, x, y, delta);
        PetHud.draw(g, PetHud.x(width), PetHud.y(height), true);
        MiningHud.draw(g, MiningHud.x(width), MiningHud.y(height), true);
    }

    private void moveDragged(int x, int y) {
        if (dragging == 1) PetHud.move(x - offsetX, y - offsetY, width, height);
        else if (dragging == 2) MiningHud.move(x - offsetX, y - offsetY, width, height);
    }
}
