package dev.skyblockshortcuts.mixin;

import dev.skyblockshortcuts.locks.ItemLocks;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.inventory.ContainerInput;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

@Mixin(MultiPlayerGameMode.class)
public abstract class GameModeLockMixin {
    @Inject(method = "handleContainerInput", at = @At("HEAD"), cancellable = true)
    private void skyblockshortcuts$preventLockedMove(int containerId, int slot, int button, ContainerInput action, Player player, CallbackInfo ci) {
        if (player.containerMenu.containerId == containerId && ItemLocks.shouldBlock(player.containerMenu, slot, button, action)) {
            ItemLocks.message("lock.protected");
            ci.cancel();
        }
    }

    @Inject(method = "dropItem", at = @At("HEAD"), cancellable = true)
    private void skyblockshortcuts$preventLockedDrop(LocalPlayer player, boolean entireStack, CallbackInfo ci) {
        if (ItemLocks.isLocked(player.getInventory().getSelectedSlot())) {
            ItemLocks.message("lock.protected");
            ci.cancel();
        }
    }
}
