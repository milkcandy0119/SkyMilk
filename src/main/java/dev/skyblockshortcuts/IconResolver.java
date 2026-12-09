package dev.skyblockshortcuts;

import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.CustomData;
import net.minecraft.world.item.component.ResolvableProfile;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Resolves vanilla/modded ids first, then SkyBlock ExtraAttributes.id values in the local inventory. */
public final class IconResolver {
    private static final String USERNAME_PREFIX = "username:";
    private static final Map<String, ItemStack> PLAYER_HEADS = new LinkedHashMap<>(64, 0.75f, true) {
        @Override protected boolean removeEldestEntry(Map.Entry<String, ItemStack> eldest) {
            return size() > 128;
        }
    };
    private IconResolver() {
    }

    public static ItemStack resolve(String iconId) {
        String id = iconId == null ? "" : iconId.trim();
        if (id.regionMatches(true, 0, USERNAME_PREFIX, 0, USERNAME_PREFIX.length())) {
            String username = id.substring(USERNAME_PREFIX.length()).trim();
            if (!username.matches("[A-Za-z0-9_]{1,16}")) return new ItemStack(Items.BARRIER);
            return PLAYER_HEADS.computeIfAbsent(username.toLowerCase(Locale.ROOT), key -> {
                ItemStack head = new ItemStack(Items.PLAYER_HEAD);
                head.set(DataComponents.PROFILE, ResolvableProfile.createUnresolved(username));
                return head;
            }).copy();
        }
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
