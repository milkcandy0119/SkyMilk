package dev.skyblockshortcuts.mixin;

import dev.skyblockshortcuts.locks.ItemLocks;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.player.Inventory;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(Minecraft.class)
public abstract class MinecraftLockMixin {
    @Inject(method = "handleKeybinds", at = @At("HEAD"))
    private void skyblockshortcuts$preventOffhandSwap(CallbackInfo ci) {
        Minecraft client = (Minecraft)(Object)this;
        if (client.player == null) return;
        if (ItemLocks.isLocked(client.player.getInventory().getSelectedSlot()) || ItemLocks.isLocked(Inventory.SLOT_OFFHAND)) {
            boolean blocked = false;
            while (client.options.keySwapOffhand.consumeClick()) blocked = true;
            if (blocked) ItemLocks.message("lock.protected");
        }
    }
}
