package dev.skyblockshortcuts.ui;

import dev.skyblockshortcuts.IconResolver;
import dev.skyblockshortcuts.ShortcutExecutor;
import dev.skyblockshortcuts.SkyBlockItemCatalog;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.config.ShortcutEntry;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.ConfirmScreen;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import com.mojang.blaze3d.platform.InputConstants;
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
    private record Choice(String label, String value) {}
    private List<Choice> itemSuggestions = List.of();
    private List<String> commandSuggestions = List.of();
    private int commandRequest;
    private int selectedSuggestion;
    private int catalogSize;

    public ShortcutEditorScreen(Screen parent, int slot) {
        super(Component.literal("Edit shortcut"));
        this.parent = parent;
        this.slot = slot;
        ShortcutEntry existing = ShortcutConfig.get().at(slot);
        this.draft = existing == null ? new ShortcutEntry() : new ShortcutEntry(existing.name, existing.icon, existing.action);
    }

    @Override protected void init() {
        SkyBlockItemCatalog.load();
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
        selectedSuggestion = 0;
        String query = value.toLowerCase(Locale.ROOT);
        if (query.isBlank()) { itemSuggestions = List.of(); return; }
        var results = new ArrayList<Choice>();
        for (var item : SkyBlockItemCatalog.search(query, 40)) results.add(new Choice(item.name() + "  [" + item.id() + "]", item.id()));
        for (var id : BuiltInRegistries.ITEM.keySet()) {
            String candidate = id.toString();
            if (candidate.contains(query)) results.add(new Choice(candidate, candidate));
        }
        if (minecraft.player != null) {
            for (var stack : minecraft.player.getInventory().getNonEquipmentItems()) {
                CustomData data = stack.get(DataComponents.CUSTOM_DATA);
                if (data == null) continue;
                var tag = data.copyTag();
                String id = tag.getCompoundOrEmpty("ExtraAttributes").getString("id").orElse(tag.getString("id").orElse(""));
                String name = stack.getHoverName().getString();
                if (!id.isEmpty() && (id.toLowerCase(Locale.ROOT).contains(query) || name.toLowerCase(Locale.ROOT).contains(query)) && results.stream().noneMatch(c -> c.value().equalsIgnoreCase(id))) results.add(new Choice(name + "  [" + id + "]", id));
            }
        }
        itemSuggestions = results.stream().limit(40).toList();
    }

    private void suggestCommands(String value) {
        int request = ++commandRequest;
        selectedSuggestion = 0;
        commandSuggestions = List.of();
        if (!value.startsWith("/") || minecraft.getConnection() == null) return;
        String command = value.substring(1);
        var connection = minecraft.getConnection();
        var parsed = connection.getCommands().parse(command, connection.getSuggestionsProvider());
        connection.getCommands().getCompletionSuggestions(parsed).thenAccept(suggestions -> minecraft.execute(() -> {
            if (request != commandRequest || !actionField.getValue().equals(value)) return;
            commandSuggestions = suggestions.getList().stream().map(s -> "/" + s.apply(command)).distinct().limit(100).toList();
        }));
    }

    @Override public boolean keyPressed(KeyEvent event) {
        int count = suggestionCount();
        if (count > 0) selectedSuggestion = Math.min(selectedSuggestion, count - 1);
        if (count > 0 && (event.isUp() || event.isDown())) {
            selectedSuggestion = Math.floorMod(selectedSuggestion + (event.isDown() ? 1 : -1), count);
            return true;
        }
        if (count > 0 && (event.isCycleFocus() || event.isConfirmation())) {
            acceptSuggestion(selectedSuggestion);
            return true;
        }
        return super.keyPressed(event);
    }

    private int suggestionCount() { return iconField.isFocused() ? itemSuggestions.size() : actionField.isFocused() ? commandSuggestions.size() : 0; }
    private int firstVisible() { return Math.max(0, Math.min(selectedSuggestion - 6, suggestionCount() - 7)); }
    private void acceptSuggestion(int index) {
        if (iconField.isFocused()) { String value = itemSuggestions.get(index).value(); iconField.setValue(value); iconField.moveCursorToEnd(false); }
        else if (actionField.isFocused()) { String value = commandSuggestions.get(index); actionField.setValue(value); actionField.moveCursorToEnd(false); }
    }

    @Override public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        int count = suggestionCount(), rows = Math.min(7, count);
        int top = (iconField.isFocused() ? 114 : 156) - rows * 14 - 2;
        int left = width / 2 - 150;
        if (count > 0 && event.button() == InputConstants.MOUSE_BUTTON_LEFT && event.x() >= left && event.x() < left + 300 && event.y() >= top && event.y() < top + rows * 14) {
            acceptSuggestion(firstVisible() + (int)(event.y() - top) / 14);
            return true;
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override public void tick() {
        super.tick();
        if (catalogSize != SkyBlockItemCatalog.size()) { catalogSize = SkyBlockItemCatalog.size(); suggestItems(iconField.getValue()); }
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
        String preview = iconField.isFocused() && !itemSuggestions.isEmpty() ? itemSuggestions.get(Math.min(selectedSuggestion, itemSuggestions.size()-1)).value() : iconField.getValue();
        graphics.item(IconResolver.resolve(preview), left + 305, 114);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        int count = suggestionCount();
        if (count > 0) {
            selectedSuggestion = Math.min(selectedSuggestion, count - 1);
            int rows = Math.min(7, count), start = firstVisible();
            int top = (iconField.isFocused() ? 114 : 156) - rows * 14 - 2;
            graphics.nextStratum();
            graphics.fill(left, top, left + 300, top + rows * 14, 0xEE101010);
            for (int i = 0; i < rows; i++) {
                int index = start + i;
                String label = iconField.isFocused() ? itemSuggestions.get(index).label() : commandSuggestions.get(index);
                graphics.text(font, font.plainSubstrByWidth(label, 292), left + 4, top + i * 14 + 3, index == selectedSuggestion ? 0xFFFFFF55 : 0xFFCCCCCC);
            }
        }
    }
}
