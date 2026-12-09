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
import net.minecraft.client.input.KeyEvent;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.component.CustomData;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public final class ShortcutEditorScreen extends Screen {
    private final Screen parent;
    private final int slot;
    private final ShortcutEntry draft;
    private EditBox nameField, iconField, actionField;
    private List<String> itemSuggestions = List.of();
    private List<String> commandSuggestions = List.of();
    private int commandRequest;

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
        iconField.setResponder(this::suggestItems);
        actionField.setResponder(this::suggestCommands);
        suggestItems(iconField.getValue());
        suggestCommands(actionField.getValue());
        addRenderableWidget(Button.builder(Component.literal("Delete"), button -> confirmDelete()).bounds(left, 196, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Test"), button -> test()).bounds(left + 102, 196, 96, 20).build());
        addRenderableWidget(Button.builder(Component.literal("Save & Done"), button -> done()).bounds(left + 204, 196, 96, 20).build());
    }

    private void suggestItems(String value) {
        String query = value.toLowerCase(Locale.ROOT);
        if (query.isBlank()) { itemSuggestions = List.of(); return; }
        var results = new java.util.TreeSet<String>();
        for (var id : BuiltInRegistries.ITEM.keySet()) {
            String candidate = id.toString();
            if (candidate.contains(query)) results.add(candidate);
        }
        if (minecraft.player != null) {
            for (var stack : minecraft.player.getInventory().getNonEquipmentItems()) {
                CustomData data = stack.get(DataComponents.CUSTOM_DATA);
                if (data == null) continue;
                String id = data.copyTag().getCompoundOrEmpty("ExtraAttributes").getString("id").orElse("");
                if (!id.isEmpty() && id.toLowerCase(Locale.ROOT).contains(query)) results.add(id);
            }
        }
        itemSuggestions = results.stream().limit(5).toList();
    }

    private void suggestCommands(String value) {
        int request = ++commandRequest;
        commandSuggestions = List.of();
        if (!value.startsWith("/") || minecraft.getConnection() == null) return;
        String command = value.substring(1);
        var connection = minecraft.getConnection();
        var parsed = connection.getCommands().parse(command, connection.getSuggestionsProvider());
        connection.getCommands().getCompletionSuggestions(parsed).thenAccept(suggestions -> minecraft.execute(() -> {
            if (request != commandRequest || !actionField.getValue().equals(value)) return;
            commandSuggestions = suggestions.getList().stream().map(s -> "/" + s.apply(command)).distinct().limit(5).toList();
        }));
    }

    @Override public boolean keyPressed(KeyEvent event) {
        if (event.isCycleFocus() && !event.hasShiftDown()) {
            if (iconField.isFocused() && !itemSuggestions.isEmpty()) {
                iconField.setValue(itemSuggestions.getFirst());
                iconField.moveCursorToEnd(false);
                return true;
            }
            if (actionField.isFocused() && !commandSuggestions.isEmpty()) {
                actionField.setValue(commandSuggestions.getFirst());
                actionField.moveCursorToEnd(false);
                return true;
            }
        }
        return super.keyPressed(event);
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
        List<String> suggestions = iconField.isFocused() ? itemSuggestions : actionField.isFocused() ? commandSuggestions : List.of();
        if (!suggestions.isEmpty()) {
            graphics.text(font, "Tab: " + String.join("  |  ", suggestions), left, 226, 0xFFFFFF55);
        }
    }
}
