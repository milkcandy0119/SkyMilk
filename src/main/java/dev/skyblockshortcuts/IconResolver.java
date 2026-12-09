package dev.skyblockshortcuts;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;

/** Resolves vanilla/modded ids first, then SkyBlock ExtraAttributes.id values in the local inventory. */
public final class IconResolver {
    private IconResolver() {
    }

    public static ItemStack resolve(String iconId) {
        String id = iconId == null ? "" : iconId.trim();
        Identifier key = Identifier.tryParse(id);
        if (key != null && BuiltInRegistries.ITEM.containsKey(key)) {
            return new ItemStack(BuiltInRegistries.ITEM.getValue(key));
        }

        Minecraft client = Minecraft.getInstance();
        if (client.player != null) {
            for (ItemStack stack : client.player.getInventory().getNonEquipmentItems()) {
                if (matchesSkyBlockId(stack, id)) return stack.copy();
            }
        }
        ItemStack fromCatalog = SkyBlockItemCatalog.resolve(id);
        if (!fromCatalog.isEmpty()) return fromCatalog;
        return new ItemStack(Items.BARRIER);
    }

    private static boolean matchesSkyBlockId(ItemStack stack, String wantedId) {
        CustomData data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;
        CompoundTag extraAttributes = data.copyTag().getCompoundOrEmpty("ExtraAttributes");
        return wantedId.equalsIgnoreCase(extraAttributes.getString("id").orElse(""))
                || wantedId.equalsIgnoreCase(data.copyTag().getString("id").orElse(""));
    }
}
