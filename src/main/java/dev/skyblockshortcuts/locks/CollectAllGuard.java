package dev.skyblockshortcuts.locks;

import net.minecraft.world.inventory.Slot;
import net.minecraft.world.item.ItemStack;
import java.util.List;
import java.util.function.Predicate;

/** Determines whether vanilla collect-all could remove an item from a locked slot. */
public final class CollectAllGuard {
    private CollectAllGuard() {}

    public static boolean wouldCollectLocked(ItemStack carried, List<Slot> slots, Predicate<Slot> locked) {
        if (carried.isEmpty() || carried.getCount() >= carried.getMaxStackSize()) return false;
        for (Slot slot : slots) {
            if (locked.test(slot) && slot.hasItem() && ItemStack.isSameItemSameComponents(slot.getItem(), carried)) return true;
        }
        return false;
    }
}
