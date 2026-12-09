package dev.skyblockshortcuts.locks;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.inventory.AbstractContainerMenu;
import net.minecraft.world.inventory.ContainerInput;
import net.minecraft.world.inventory.Slot;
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

    public static boolean isLocked(int index) { return index >= 0 && locks().contains(index); }
    public static boolean isLocked(Slot slot) { return isLocked(playerSlot(slot)); }
    public static Integer partner(int index) { return pairs().get(index); }
    public static boolean anyLocked() { return !locks().isEmpty(); }
    public static boolean isHotbar(int index) { return index >= 0 && index < 9; }

    public static void toggle(Slot slot) {
        int index = playerSlot(slot);
        if (index < 0 || !slot.hasItem() || scope() == null || loadFailed) { message("lock.unavailable"); return; }
        Set<Integer> set = locks();
        boolean added = set.add(index);
        if (!added) set.remove(index);
        if (!save()) { if (added) set.remove(index); else set.add(index); message("lock.save_failed"); return; }
        message(added ? "lock.locked" : "lock.unlocked");
    }

    public static void bind(int first, int second) {
        if (scope() == null || loadFailed || first < 0 || second < 0 || first == second || !(isHotbar(first) ^ isHotbar(second))) {
            message("lock.bind_requires_hotbar"); return;
        }
        if (isLocked(first) || isLocked(second)) { message("lock.bind_locked"); return; }
        Map<Integer, Integer> map = pairs();
        Map<Integer, Integer> previous = new HashMap<>(map);
        if (java.util.Objects.equals(map.get(first), second)) {
            map.remove(first); map.remove(second);
        } else {
            removePair(map, first); removePair(map, second);
            map.put(first, second); map.put(second, first);
        }
        if (!save()) { map.clear(); map.putAll(previous); message("lock.save_failed"); return; }
        message(map.containsKey(first) ? "lock.bound" : "lock.unbound");
    }

    private static void removePair(Map<Integer, Integer> map, int index) {
        Integer other = map.remove(index);
        if (other != null) map.remove(other);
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
        // Quick move and collect-all can affect slots other than the clicked one.
        return action == ContainerInput.QUICK_MOVE || action == ContainerInput.PICKUP_ALL;
    }
}
