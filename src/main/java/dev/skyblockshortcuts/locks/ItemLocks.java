package dev.skyblockshortcuts.locks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import dev.skyblockshortcuts.config.ShortcutConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.ChestMenu;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.item.ItemStack;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;

/** Player-inventory slot locks and bindings, scoped to the player and server. */
public final class ItemLocks {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("skyblock-shortcuts-locks.json");
    private static ItemLocks state = new ItemLocks();
    private Map<String, Set<Integer>> locked = new HashMap<>();
    private Map<String, Map<Integer, Integer>> bindings = new HashMap<>();
    private static boolean loadFailed;

    public static void load() {
        if (!Files.exists(PATH)) return;
        try {
            ItemLocks loaded = GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), ItemLocks.class);
            if (loaded == null || loaded.locked == null || loaded.bindings == null) throw new IOException("Invalid configuration");
            state = loaded;
            // Preserve protection if a previous test build saved a conflicting lock and link.
            state.locked.forEach((key, set) -> {
                Map<Integer, Integer> map = state.bindings.get(key);
                if (set != null && map != null) SlotStates.enforceExclusive(set, map);
            });
        } catch (Exception e) {
            loadFailed = true;
            SkyBlockShortcutsClient.LOGGER.warning("Item locks could not be loaded; changes are disabled: " + e.getMessage());
        }
    }

    private static boolean save() {
        if (loadFailed) return false;
        try {
            Files.createDirectories(PATH.getParent());
            Path temp = PATH.resolveSibling(PATH.getFileName() + ".tmp");
            Files.writeString(temp, GSON.toJson(state), StandardCharsets.UTF_8);
            Files.move(temp, PATH, java.nio.file.StandardCopyOption.REPLACE_EXISTING);
            return true;
        } catch (IOException e) {
            SkyBlockShortcutsClient.LOGGER.warning("Item locks could not be saved: " + e.getMessage());
            return false;
        }
    }

    private static String scope() {
        Minecraft client = Minecraft.getInstance();
        if (client.player == null) return null;
        var server = client.getCurrentServer();
        // Single-player worlds use their save name rather than sharing an account-wide lock set.
        String serverId = server != null ? server.ip.toLowerCase(java.util.Locale.ROOT)
                : client.getSingleplayerServer() != null ? "local:" + client.getSingleplayerServer().getWorldData().getLevelName() : null;
        return serverId == null ? null : client.player.getUUID() + "@" + serverId;
    }

    private static Set<Integer> locks() {
        String key = scope();
        return key == null ? Set.of() : state.locked.computeIfAbsent(key, ignored -> new HashSet<>());
    }

    private static Map<Integer, Integer> pairs() {
        String key = scope();
        return key == null ? Map.of() : state.bindings.computeIfAbsent(key, ignored -> new HashMap<>());
    }

    public static int playerSlot(Slot slot) {
        Minecraft client = Minecraft.getInstance();
        if (slot == null || client.player == null || slot.container != client.player.getInventory()) return -1;
        int index = slot.getContainerSlot();
        return index >= 0 && index <= 40 ? index : -1;
    }

    public static boolean isLocked(int index) { return ShortcutConfig.get().slotLockEnabled && index >= 0 && locks().contains(index); }
    public static boolean isLocked(Slot slot) { return isLocked(playerSlot(slot)); }
    public static Integer partner(int index) { return ShortcutConfig.get().slotSwapEnabled ? pairs().get(index) : null; }
    public static boolean hasMultiplePartners(int index) { return ShortcutConfig.get().slotSwapEnabled && SlotStates.hasMultiplePartners(pairs(), index); }
    public static boolean anyLocked() { return ShortcutConfig.get().slotLockEnabled && !locks().isEmpty(); }
    public static boolean isHotbar(int index) { return SlotStates.isHotbar(index); }

    public static void toggle(Slot slot) {
        int index = playerSlot(slot);
        if (index < 0 || scope() == null || loadFailed) { message("lock.unavailable"); return; }
        if (pairs().containsKey(index) ? !ShortcutConfig.get().slotSwapEnabled : !ShortcutConfig.get().slotLockEnabled) { message("lock.unavailable"); return; }
        Set<Integer> set = locks();
        Map<Integer, Integer> map = pairs();
        Set<Integer> oldLocks = new HashSet<>(set);
        Map<Integer, Integer> oldPairs = new HashMap<>(map);
        SlotStates.Change change = SlotStates.tap(set, map, index, slot.hasItem());
        if (change == SlotStates.Change.EMPTY) { message("lock.unavailable"); return; }
        if (!save()) { set.clear(); set.addAll(oldLocks); map.clear(); map.putAll(oldPairs); message("lock.save_failed"); return; }
        switch (change) {
            case LOCKED -> { message("lock.locked"); sound(0.8f); }
            case UNLOCKED -> { message("lock.unlocked"); sound(1.2f); }
            case UNBOUND -> { message("lock.unbound"); sound(0.55f); }
            default -> { }
        }
    }

    public static void bind(int first, int second) {
        if (!ShortcutConfig.get().slotSwapEnabled) return;
        if (scope() == null || loadFailed) { message("lock.unavailable"); return; }
        Map<Integer, Integer> map = pairs();
        Map<Integer, Integer> previous = new HashMap<>(map);
        SlotStates.Change change = SlotStates.bind(locks(), map, first, second);
        if (change == SlotStates.Change.INVALID_PAIR) { message("lock.bind_requires_hotbar"); return; }
        if (change == SlotStates.Change.LOCKED_PAIR) { message("lock.bind_locked"); return; }
        if (!save()) { map.clear(); map.putAll(previous); message("lock.save_failed"); return; }
        message(change == SlotStates.Change.BOUND ? "lock.bound" : "lock.unbound");
        sound(change == SlotStates.Change.BOUND ? 1.6f : 0.55f);
    }

    private static void sound(float pitch) {
        Minecraft.getInstance().getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }

    public static void message(String key) {
        var player = Minecraft.getInstance().player;
        if (player != null) player.sendOverlayMessage(Component.translatable("skyblockshortcuts." + key));
    }

    /** Block operations that can move a locked player slot, including indirect hotbar swaps. */
    public static boolean shouldBlock(AbstractContainerMenu menu, int slotId, int button, ContainerInput action) {
        if (!anyLocked()) return false;
        Slot slot = slotId >= 0 && slotId < menu.slots.size() ? menu.getSlot(slotId) : null;
        if (isLocked(slot)) return true;
        if (action == ContainerInput.SWAP && isLocked(button)) return true;
        if (action == ContainerInput.QUICK_MOVE && slot != null && slot.hasItem()) {
            ItemStack moving = slot.getItem();
            if (menu.getClass() == InventoryMenu.class) {
                // Crafting output can be replenished and quick-moved repeatedly.
                if (slotId == 0) return couldReachLocked(menu, slot, moving);
                int start, end;
                boolean reverse = false;
                if (slotId == 0) { start = 9; end = 45; reverse = true; }
                else if (slotId >= 1 && slotId < 9) { start = 9; end = 45; }
                else {
                    EquipmentSlot equipment = Minecraft.getInstance().player.getEquipmentSlotForItem(moving);
                    int armorSlot = 8 - equipment.getIndex();
                    if (equipment.getType() == EquipmentSlot.Type.HUMANOID_ARMOR && !menu.getSlot(armorSlot).hasItem()) {
                        start = armorSlot; end = armorSlot + 1;
                    } else if (equipment == EquipmentSlot.OFFHAND && !menu.getSlot(45).hasItem()) {
                        start = 45; end = 46;
                    } else if (slotId >= 9 && slotId < 36) { start = 36; end = 45; }
                    else if (slotId >= 36 && slotId < 45) { start = 9; end = 36; }
                    else { start = 9; end = 45; }
                }
                // A partial equipment move may repeat with a different destination.
                if (end == start + 1 && moving.getCount() > menu.getSlot(start).getMaxStackSize(moving)) {
                    return couldReachLocked(menu, slot, moving);
                }
                return quickMoveTouchesLock(menu, moving, start, end, reverse);
            }
            if (menu.getClass() == ChestMenu.class) {
                int chestSlots = ((ChestMenu) menu).getRowCount() * 9;
                return slotId < chestSlots
                        ? quickMoveTouchesLock(menu, moving, chestSlots, menu.slots.size(), true)
                        : quickMoveTouchesLock(menu, moving, 0, chestSlots, false);
            }
            // Unknown menus may have custom transfer rules; retain conservative protection.
            return couldReachLocked(menu, slot, moving);
        }
        if (action == ContainerInput.PICKUP_ALL) {
            return CollectAllGuard.wouldCollectLocked(menu.getCarried(), menu.slots, ItemLocks::isLocked);
        }
        return false;
    }

    private static boolean quickMoveTouchesLock(AbstractContainerMenu menu, ItemStack moving, int start, int end, boolean reverse) {
        return QuickMoveGuard.touchesLocked(start, end, reverse, moving.getCount(), moving.isStackable(), new QuickMoveGuard.Destination() {
            public int mergeCapacity(int index) {
                Slot target = menu.getSlot(index);
                ItemStack existing = target.getItem();
                if (existing.isEmpty() || !ItemStack.isSameItemSameComponents(existing, moving)) return 0;
                return Math.max(0, target.getMaxStackSize(existing) - existing.getCount());
            }
            public int emptyCapacity(int index) {
                Slot target = menu.getSlot(index);
                return target.getItem().isEmpty() && target.mayPlace(moving) ? target.getMaxStackSize(moving) : 0;
            }
            public boolean locked(int index) { return isLocked(menu.getSlot(index)); }
        });
    }

    private static boolean couldReachLocked(AbstractContainerMenu menu, Slot source, ItemStack moving) {
        for (Slot destination : menu.slots) {
            if (destination == source || !isLocked(destination)) continue;
            ItemStack existing = destination.getItem();
            if ((existing.isEmpty() && destination.mayPlace(moving)) || (moving.isStackable()
                    && ItemStack.isSameItemSameComponents(existing, moving)
                    && existing.getCount() < destination.getMaxStackSize(existing))) return true;
        }
        return false;
    }
}
