package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.IconResolver;
import dev.skyblockshortcuts.ShortcutExecutor;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.config.ShortcutEntry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import org.jetbrains.annotations.Nullable;

/** In-game editor. It deliberately uses vanilla widgets so it needs no extra configuration library. */
public final class ShortcutEditorScreen extends Screen {
    private final @Nullable Screen parent;
    private int selected;
    private EditBox nameField;
    private EditBox iconField;
    private EditBox actionField;

    public ShortcutEditorScreen(@Nullable Screen parent) {
        super(Component.literal("SkyBlock Command Shortcuts"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        int left = this.width / 2 - 150;
        this.nameField = addRenderableWidget(new EditBox(font, left, 72, 300, 20, Component.literal("Button name")));
        this.iconField = addRenderableWidget(new EditBox(font, left, 114, 300, 20, Component.literal("Icon item ID")));
        this.actionField = addRenderableWidget(new EditBox(font, left, 156, 300, 20, Component.literal("Command or function")));
        this.nameField.setMaxLength(48);
        this.iconField.setMaxLength(128);
        this.actionField.setMaxLength(256);

        addRenderableWidget(Button.builder(Component.literal("< Previous"), button -> move(-1))
                .bounds(left, 196, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Next >"), button -> move(1))
                .bounds(left + 102, 196, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("+ Add"), button -> addShortcut())
                .bounds(left + 204, 196, 96, 20).build());

        addRenderableWidget(Button.builder(Component.literal("Delete"), button -> deleteShortcut())
                .bounds(left, 222, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Test"), button -> testShortcut())
                .bounds(left + 102, 222, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Save & Done"), button -> done())
                .bounds(left + 204, 222, 96, 20).build());
        loadSelected();
    }

    private void move(int delta) {
        saveFields();
        int size = ShortcutConfig.get().shortcuts.size();
        if (size > 0) selected = Math.floorMod(selected + delta, size);
        rebuildWidgets();
    }

    private void addShortcut() {
        saveFields();
        ShortcutConfig.get().shortcuts.add(new ShortcutEntry());
        selected = ShortcutConfig.get().shortcuts.size() - 1;
        rebuildWidgets();
    }

    private void deleteShortcut() {
        if (ShortcutConfig.get().shortcuts.isEmpty()) return;
        ShortcutConfig.get().shortcuts.remove(selected);
        if (selected >= ShortcutConfig.get().shortcuts.size()) selected = Math.max(0, ShortcutConfig.get().shortcuts.size() - 1);
        rebuildWidgets();
    }

    private void testShortcut() {
        saveFields();
        ShortcutEntry entry = current();
        if (entry != null) ShortcutExecutor.execute(entry);
    }

    private void done() {
        saveFields();
        ShortcutConfig.save();
        minecraft.gui.setScreen(parent);
    }

    private void saveFields() {
        ShortcutEntry entry = current();
        if (entry == null || nameField == null) return;
        entry.name = nameField.getValue().trim();
        entry.icon = iconField.getValue().trim();
        entry.action = actionField.getValue().trim();
    }

    private void loadSelected() {
        ShortcutEntry entry = current();
        boolean hasEntry = entry != null;
        nameField.setValue(hasEntry ? entry.name : "");
        iconField.setValue(hasEntry ? entry.icon : "");
        actionField.setValue(hasEntry ? entry.action : "");
        nameField.active = hasEntry;
        iconField.active = hasEntry;
        actionField.active = hasEntry;
    }

    private @Nullable ShortcutEntry current() {
        if (ShortcutConfig.get().shortcuts.isEmpty()) return null;
        selected = Math.min(selected, ShortcutConfig.get().shortcuts.size() - 1);
        return ShortcutConfig.get().shortcuts.get(selected);
    }

    @Override
    public void onClose() {
        done();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        extractBackground(graphics, mouseX, mouseY, delta);
        graphics.centeredText(font, title, width / 2, 24, 0xFFFFFF);
        int count = ShortcutConfig.get().shortcuts.size();
        graphics.centeredText(font, "Shortcut " + (count == 0 ? 0 : selected + 1) + " / " + count, width / 2, 46, 0xA0A0A0);
        int left = width / 2 - 150;
        graphics.text(font, "Button name", left, 59, 0xFFFFFF);
        graphics.text(font, "Icon: Minecraft item ID or SkyBlock ExtraAttributes.id", left, 101, 0xFFFFFF);
        graphics.text(font, "Command (starts with /), or functions: open_editor, close_screen", left, 143, 0xFFFFFF);
        if (iconField != null && !iconField.getValue().isBlank()) {
            graphics.item(IconResolver.resolve(iconField.getValue()), left + 305, 114);
        }
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}

