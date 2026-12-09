package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.IconResolver;
import dev.skyblockshortcuts.ShortcutExecutor;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.config.ShortcutEntry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;

public final class ShortcutEditorScreen extends Screen {
    private final Screen parent;
    private final int slot;
    private final ShortcutEntry draft;
    private EditBox nameField, iconField, actionField;

    public ShortcutEditorScreen(Screen parent, int slot) {
        super(Component.literal("Edit shortcut"));
        this.parent = parent;
        this.slot = slot;
        ShortcutEntry existing = ShortcutConfig.get().at(slot);
        this.draft = existing == null ? new ShortcutEntry() : new ShortcutEntry(existing.name, existing.icon, existing.action);
    }

    @Override protected void init() {
        int left = width / 2 - 150;
        nameField = addRenderableWidget(new EditBox(font, left, 72, 300, 20, Component.literal("Button name")));
        iconField = addRenderableWidget(new EditBox(font, left, 114, 300, 20, Component.literal("Icon item ID")));
        actionField = addRenderableWidget(new EditBox(font, left, 156, 300, 20, Component.literal("Command or function")));
        nameField.setMaxLength(48); iconField.setMaxLength(128); actionField.setMaxLength(256);
        nameField.setValue(draft.name); iconField.setValue(draft.icon); actionField.setValue(draft.action);
        addRenderableWidget(Button.builder(Component.literal("Delete"), button -> confirmDelete()).bounds(left, 196, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Test"), button -> test()).bounds(left + 102, 196, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Save & Done"), button -> done()).bounds(left + 204, 196, 96, 20).build());
    }

    private void updateDraft() {
        draft.name = nameField.getValue().trim();
        draft.icon = iconField.getValue().trim();
        draft.action = actionField.getValue().trim();
    }

    private void test() { updateDraft(); ShortcutExecutor.execute(draft); }

    private void done() {
        updateDraft();
        ShortcutConfig.get().set(slot, draft);
        ShortcutConfig.save();
        minecraft.gui.setScreen(parent);
    }

    private void confirmDelete() {
        updateDraft();
        minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
            if (confirmed) {
                ShortcutConfig.get().set(slot, null);
                ShortcutConfig.save();
                minecraft.gui.setScreen(parent);
            } else minecraft.gui.setScreen(this);
        }, Component.literal("Delete shortcut?"), Component.literal(draft.name), Component.literal("Delete"), Component.literal("Cancel")));
    }

    @Override public void onClose() { minecraft.gui.setScreen(parent); }

    @Override public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.centeredText(font, title, width / 2, 24, 0xFFFFFFFF);
        int left = width / 2 - 150;
        graphics.text(font, "Button name", left, 59, 0xFFFFFFFF);
        graphics.text(font, "Icon: Minecraft item ID or SkyBlock item ID", left, 101, 0xFFFFFFFF);
        graphics.text(font, "Command (starts with /) or local function", left, 143, 0xFFFFFFFF);
        graphics.item(IconResolver.resolve(iconField.getValue()), left + 305, 114);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }
}
