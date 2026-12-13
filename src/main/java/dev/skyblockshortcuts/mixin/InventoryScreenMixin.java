package dev.skyblockshortcuts.mixin;

import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.config.ShortcutEntry;
import dev.skyblockshortcuts.config.ShortcutLayout;
import net.minecraft.client.gui.screens.ConfirmScreen;
import dev.skyblockshortcuts.ui.ShortcutIconButton;
import dev.skyblockshortcuts.ui.ShortcutPageControl;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractRecipeBookScreen;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.gui.screens.recipebook.RecipeBookComponent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.InventoryMenu;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the configured one-click command buttons to the left of the player's inventory. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin extends AbstractRecipeBookScreen<InventoryMenu> {
    protected InventoryScreenMixin(InventoryMenu menu, RecipeBookComponent<?> recipeBook, Inventory inventory, Component title) {
        super(menu, recipeBook, inventory, title);
    }

    @Inject(method = "init", at = @At("TAIL"))
    private void skyblockshortcuts$addShortcutButtons(CallbackInfo ci) {
        if (!ShortcutConfig.get().shortcutsEnabled) return;
        var config = ShortcutConfig.get();
        if (config.showShortcutControls || SkyBlockShortcutsClient.editing || config.pageCount() > 1) {
            addRenderableWidget(new ShortcutPageControl(leftPos + 178, topPos + 178, (InventoryScreen)(Object)this));
        }
        for (int index = 0; index < ShortcutConfig.MAX_SHORTCUTS; index++) {
            ShortcutEntry entry = config.at(index);
            if (config.isFreeLayout()) {
                if (entry == null) continue;
                int x = entry.freeX != null ? entry.freeX : ShortcutLayout.gridX(index);
                int y = entry.freeY != null ? entry.freeY : ShortcutLayout.gridY(index);
                addRenderableWidget(new ShortcutIconButton(leftPos + x, topPos + y, index, entry, (InventoryScreen)(Object)this));
            } else if (entry != null || SkyBlockShortcutsClient.editing) {
                addRenderableWidget(new ShortcutIconButton(leftPos + ShortcutLayout.gridX(index), topPos + ShortcutLayout.gridY(index), index, entry, (InventoryScreen)(Object)this));
            }
        }
        int editY = topPos + 178;
        if (config.showShortcutControls || SkyBlockShortcutsClient.editing) {
            addRenderableWidget(Button.builder(Component.translatable(SkyBlockShortcutsClient.editing ? "skyblockshortcuts.button.done" : "skyblockshortcuts.button.edit"), button -> SkyBlockShortcutsClient.openEditor())
                    .tooltip(Tooltip.create(Component.translatable("skyblockshortcuts.tooltip.edit")))
                    .bounds(leftPos - 46, editY, 42, 20).build());
        }
        if (SkyBlockShortcutsClient.editing) {
            addRenderableWidget(Button.builder(Component.translatable(config.isFreeLayout() ? "skyblockshortcuts.shortcut_layout.free" : "skyblockshortcuts.shortcut_layout.fixed"), button -> {
                InventoryScreen parent = (InventoryScreen)(Object)this;
                boolean free = !config.isFreeLayout();
                minecraft.gui.setScreen(new ConfirmScreen(confirmed -> {
                    if (confirmed) {
                        if (config.switchShortcutLayout(free)) ShortcutConfig.save();
                        else if (minecraft.player != null) minecraft.player.sendOverlayMessage(Component.translatable("skyblockshortcuts.layout.full"));
                    }
                    minecraft.gui.setScreen(parent);
                }, Component.translatable("skyblockshortcuts.shortcut_layout.confirm"),
                        Component.translatable(free ? "skyblockshortcuts.shortcut_layout.to_free" : "skyblockshortcuts.shortcut_layout.to_fixed"),
                        Component.translatable("gui.yes"), Component.translatable("gui.no")));
            }).bounds(leftPos - 92, editY, 42, 20).build());
        }
        if (config.showShortcutControls || SkyBlockShortcutsClient.editing) {
            addRenderableWidget(Button.builder(tooltipModeLabel(), button -> {
                ShortcutConfig.get().cycleTooltipMode();
                ShortcutConfig.save();
                button.setMessage(tooltipModeLabel());
                button.setTooltip(Tooltip.create(Component.translatable("skyblockshortcuts.tooltip.mode", tooltipModeLabel())));
                for (var child : children()) {
                    if (child instanceof ShortcutIconButton shortcut) shortcut.refreshTooltip();
                }
            }).tooltip(Tooltip.create(Component.translatable("skyblockshortcuts.tooltip.mode", tooltipModeLabel())))
                    .bounds(leftPos - 44, topPos - 22, 42, 20).build());
        }
    }

    @Override public void onClose() {
        SkyBlockShortcutsClient.finishEditing();
        super.onClose();
    }

    private static Component tooltipModeLabel() {
        return Component.translatable("skyblockshortcuts.mode." + ShortcutConfig.get().tooltipMode().name().toLowerCase(java.util.Locale.ROOT));
    }
}
