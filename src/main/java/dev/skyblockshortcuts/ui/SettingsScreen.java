package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.config.ShortcutConfig;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;

public final class SettingsScreen extends Screen {
    private final Screen parent;
    private int contentY;
    public SettingsScreen(Screen parent) { super(Component.translatable("skyblockshortcuts.settings.title")); this.parent = parent; }
    @Override protected void init() {
        int x = width / 2 - 100, y = Math.max(14, (height - 191) / 2);
        contentY = y;
        var c = ShortcutConfig.get();
        toggle(x, y + 11, "shortcuts", () -> c.shortcutsEnabled, value -> c.shortcutsEnabled = value);
        toggle(x, y + 33, "controls", () -> c.showShortcutControls, value -> c.showShortcutControls = value);
        toggle(x, y + 68, "lock", () -> c.slotLockEnabled, value -> c.slotLockEnabled = value);
        toggle(x, y + 90, "swap", () -> c.slotSwapEnabled, value -> c.slotSwapEnabled = value);
        toggle(x, y + 125, "pet", () -> c.petHudEnabled, value -> c.petHudEnabled = value);
        addRenderableWidget(Button.builder(Component.translatable("skyblockshortcuts.settings.layout"), b -> minecraft.gui.setScreen(new HudLayoutScreen(this))).bounds(x, y + 147, 200, 20).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x, y + 171, 200, 20).build());
    }
    private void toggle(int x, int y, String key, BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(label(key, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean()); ShortcutConfig.save(); b.setMessage(label(key, get.getAsBoolean()));
        }).bounds(x, y, 200, 20).build());
    }
    private Component label(String key, boolean enabled) { return Component.translatable("skyblockshortcuts.settings." + key, Component.translatable(enabled ? "options.on" : "options.off")); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        g.centeredText(font, title, width / 2, contentY - 13, 0xFFFFFFFF);
        g.centeredText(font, Component.translatable("skyblockshortcuts.settings.category.shortcuts"), width / 2, contentY, 0xFFFFFFFF);
        g.centeredText(font, Component.translatable("skyblockshortcuts.settings.category.slots"), width / 2, contentY + 57, 0xFFFFFFFF);
        g.centeredText(font, Component.translatable("skyblockshortcuts.settings.category.pet"), width / 2, contentY + 114, 0xFFFFFFFF);
        super.extractRenderState(g, x, y, delta);
    }
}
