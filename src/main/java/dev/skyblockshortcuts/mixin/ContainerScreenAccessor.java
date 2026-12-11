package dev.skyblockshortcuts.mixin;

import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.world.inventory.Slot;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(AbstractContainerScreen.class)
public interface ContainerScreenAccessor {
    @Accessor("leftPos") int skyblockshortcuts$getLeft();
    @Accessor("topPos") int skyblockshortcuts$getTop();
    @Accessor("imageWidth") int skyblockshortcuts$getImageWidth();
    @Accessor("imageHeight") int skyblockshortcuts$getImageHeight();
}
