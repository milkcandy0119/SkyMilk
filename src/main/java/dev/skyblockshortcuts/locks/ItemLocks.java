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
import net.minecraft.world.inventory.Slot;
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
            // A quick move can also fill an empty or matching locked slot.
            for (Slot destination : menu.slots) {
                if (destination == slot || !isLocked(destination) || !destination.mayPlace(moving)) continue;
                ItemStack existing = destination.getItem();
                if (existing.isEmpty() || (ItemStack.isSameItemSameComponents(existing, moving)
                        && existing.getCount() < Math.min(existing.getMaxStackSize(), destination.getMaxStackSize(moving)))) {
                    return true;
                }
            }
        }
        if (action == ContainerInput.PICKUP_ALL) {
            return CollectAllGuard.wouldCollectLocked(menu.getCarried(), menu.slots, ItemLocks::isLocked);
        }
        return false;
    }
}
