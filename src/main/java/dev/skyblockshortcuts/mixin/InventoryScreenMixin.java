package dev.skyblockshortcuts.mixin;

import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.config.ShortcutEntry;
import dev.skyblockshortcuts.ui.ShortcutIconButton;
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
        for (int index = 0; index < 32; index++) {
            int column = index / 8;
            int x = column < 2 ? leftPos - 22 * (column + 1) : leftPos + imageWidth + 2 + 22 * (column - 2);
            int y = topPos + (index % 8) * 22;
            ShortcutEntry entry = ShortcutConfig.get().at(index);
            if (entry != null || SkyBlockShortcutsClient.editing) {
                addRenderableWidget(new ShortcutIconButton(x, y, index, entry, (InventoryScreen)(Object)this));
            }
        }
        addRenderableWidget(Button.builder(Component.translatable(SkyBlockShortcutsClient.editing ? "skyblockshortcuts.button.done" : "skyblockshortcuts.button.edit"), button -> SkyBlockShortcutsClient.openEditor())
                .tooltip(Tooltip.create(Component.translatable("skyblockshortcuts.tooltip.edit")))
                .bounds(leftPos - 46, topPos + 178, 42, 20).build());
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

    private static Component tooltipModeLabel() {
        return Component.translatable("skyblockshortcuts.mode." + ShortcutConfig.get().tooltipMode().name().toLowerCase(java.util.Locale.ROOT));
    }
}
