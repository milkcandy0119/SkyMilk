package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.config.ShortcutConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class SettingsScreen extends Screen {
    private final Screen parent;
    public SettingsScreen(Screen parent) { super(Component.translatable("skyblockshortcuts.settings.title")); this.parent = parent; }
    @Override protected void init() {
        int x = width / 2 - 100, y = height / 2 - 45;
        addRenderableWidget(Button.builder(toggleLabel(), b -> { ShortcutConfig.get().petHudEnabled = !ShortcutConfig.get().petHudEnabled; ShortcutConfig.save(); b.setMessage(toggleLabel()); }).bounds(x, y, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("skyblockshortcuts.settings.layout"), b -> minecraft.gui.setScreen(new HudLayoutScreen(this))).bounds(x, y + 24, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x, y + 62, 200, 20).build());
    }
    private Component toggleLabel() { return Component.translatable("skyblockshortcuts.settings.pet", Component.translatable(ShortcutConfig.get().petHudEnabled ? "options.on" : "options.off")); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        g.centeredText(font, title, width / 2, height / 2 - 76, 0xFFFFFFFF);
        super.extractRenderState(g, x, y, delta);
    }
}
