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
        int x = width / 2 - 100, y = Math.max(13, (height - 226) / 2);
        contentY = y;
        var c = ShortcutConfig.get();
        toggle(x, y + 10, "shortcuts", () -> c.shortcutsEnabled, value -> c.shortcutsEnabled = value);
        toggle(x, y + 28, "controls", () -> c.showShortcutControls, value -> c.showShortcutControls = value);
        toggle(x, y + 57, "lock", () -> c.slotLockEnabled, value -> c.slotLockEnabled = value);
        toggle(x, y + 75, "swap", () -> c.slotSwapEnabled, value -> c.slotSwapEnabled = value);
        toggle(x, y + 104, "pet", () -> c.petHudEnabled, value -> c.petHudEnabled = value);
        addRenderableWidget(Button.builder(Component.translatable("skyblockshortcuts.settings.layout"), b -> minecraft.gui.setScreen(new HudLayoutScreen(this))).bounds(x, y + 122, 200, 17).build());
        toggle(x, y + 151, "mining", () -> c.miningHudEnabled, value -> c.miningHudEnabled = value);
        toggle(x, y + 169, "mining_alert", () -> c.miningReadyAlert, value -> c.miningReadyAlert = value);
        addRenderableWidget(Button.builder(readySourceLabel(c.miningReadyFromTimer), b -> {
            c.miningReadyFromTimer = !c.miningReadyFromTimer;
            ShortcutConfig.save();
            b.setMessage(readySourceLabel(c.miningReadyFromTimer));
        }).bounds(x, y + 187, 200, 17).build());
        addRenderableWidget(Button.builder(Component.translatable("gui.done"), b -> onClose()).bounds(x, y + 206, 200, 20).build());
    }
    private void toggle(int x, int y, String key, BooleanSupplier get, Consumer<Boolean> set) {
        addRenderableWidget(Button.builder(label(key, get.getAsBoolean()), b -> {
            set.accept(!get.getAsBoolean()); ShortcutConfig.save(); b.setMessage(label(key, get.getAsBoolean()));
        }).bounds(x, y, 200, 17).build());
    }
    private Component label(String key, boolean enabled) { return Component.translatable("skyblockshortcuts.settings." + key, Component.translatable(enabled ? "options.on" : "options.off")); }
    private Component readySourceLabel(boolean timer) { return Component.translatable(timer ? "skyblockshortcuts.settings.mining_source_timer" : "skyblockshortcuts.settings.mining_source_chat"); }
    @Override public void onClose() { minecraft.gui.setScreen(parent); }
    @Override public void extractRenderState(GuiGraphicsExtractor g, int x, int y, float delta) {
        g.centeredText(font, title, width / 2, contentY - 13, 0xFFFFFFFF);
        category(g, "shortcuts", contentY);
        category(g, "slots", contentY + 47);
        category(g, "pet", contentY + 94);
        category(g, "mining", contentY + 141);
        super.extractRenderState(g, x, y, delta);
    }

    private void category(GuiGraphicsExtractor g, String key, int y) {
        Component text = Component.translatable("skyblockshortcuts.settings.category." + key);
        int center = width / 2;
        int halfText = (font.width(text) + 1) / 2;
        g.fill(center - 100, y - 1, center + 100, y + 10, 0xB0101920);
        g.fill(center - 100, y + 4, center - halfText - 6, y + 6, 0xFF40C9D4);
        g.fill(center + halfText + 6, y + 4, center + 100, y + 6, 0xFF40C9D4);
        g.centeredText(font, text, center, y, 0xFF8BEAF0);
    }
}
