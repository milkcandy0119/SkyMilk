package dev.skyblockshortcuts.mixin;

import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.config.ShortcutEntry;
import dev.skyblockshortcuts.ui.ShortcutIconButton;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.network.chat.Component;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/** Adds the configured one-click command buttons to the left of the player's inventory. */
@Mixin(InventoryScreen.class)
public abstract class InventoryScreenMixin {
    @Shadow protected int leftPos;
    @Shadow protected int topPos;

    @Shadow protected abstract <T extends net.minecraft.client.gui.components.events.GuiEventListener
            & net.minecraft.client.gui.components.Renderable
            & net.minecraft.client.gui.narration.NarratableEntry> T addRenderableWidget(T widget);

    @Inject(method = "init", at = @At("TAIL"))
    private void skyblockshortcuts$addShortcutButtons(CallbackInfo ci) {
        int x = leftPos - 24;
        int y = topPos;
        int maxButtons = Math.min(8, ShortcutConfig.get().shortcuts.size());
        for (int index = 0; index < maxButtons; index++) {
            ShortcutEntry entry = ShortcutConfig.get().shortcuts.get(index);
            addRenderableWidget(new ShortcutIconButton(x, y + index * 22, entry));
        }
        addRenderableWidget(Button.builder(Component.literal("⚙"), button -> SkyBlockShortcutsClient.openEditor())
                .bounds(x, y + maxButtons * 22 + 2, 20, 20).build());
    }
}
