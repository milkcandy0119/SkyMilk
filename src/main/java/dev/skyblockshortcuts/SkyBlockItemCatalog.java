package dev.skyblockshortcuts;

import com.google.gson.*;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.*;
import java.util.concurrent.CompletableFuture;

/** Optional catalog maintained by other SkyBlock mods, loaded off the render thread. */
public final class SkyBlockItemCatalog {
    public record Entry(String id, String name, JsonObject data) {}
    private static volatile List<Entry> entries = List.of();
    private static volatile Map<String, Entry> byId = Map.of();
    private static final Map<String, ItemStack> icons = new HashMap<>();
    private static boolean started;
    public static int size() { return entries.size(); }

    public static synchronized void load() {
        if (started) return;
        started = true;
        Path path = Minecraft.getInstance().gameDirectory.toPath().resolve("skyblock-repo-cache/items.min.json");
        CompletableFuture.runAsync(() -> {
            if (!Files.isRegularFile(path)) return;
            try (var reader = Files.newBufferedReader(path)) {
                JsonArray array = JsonParser.parseReader(reader).getAsJsonArray();
                var found = new ArrayList<Entry>();
                var index = new HashMap<String, Entry>();
                for (JsonElement element : array) {
                    try {
                        JsonObject item = element.getAsJsonObject();
                        JsonObject components = item.getAsJsonObject("components");
                        JsonObject custom = components.getAsJsonObject("minecraft:custom_data");
                        String id = custom.get("id").getAsString();
                        JsonElement nameData = components.get("minecraft:custom_name");
                        String name = nameData != null && nameData.isJsonObject() && nameData.getAsJsonObject().has("text") ? nameData.getAsJsonObject().get("text").getAsString() : id;
                        name = name.replaceAll("(?i)§[0-9a-fk-or]", "");
                        Entry entry = new Entry(id, name, item);
                        found.add(entry); index.putIfAbsent(id.toUpperCase(Locale.ROOT), entry);
                    } catch (RuntimeException ignored) { }
                }
                entries = List.copyOf(found);
                byId = Map.copyOf(index);
            } catch (Exception e) {
                SkyBlockShortcutsClient.LOGGER.warning("Could not load SkyBlock item catalog: " + e.getMessage());
            }
        });
    }

    public static List<Entry> search(String query, int limit) {
        String q = query.toLowerCase(Locale.ROOT);
        return entries.stream().filter(e -> e.name().toLowerCase(Locale.ROOT).contains(q) || e.id().toLowerCase(Locale.ROOT).contains(q)).limit(limit).toList();
    }

    public static String nameForId(String id) {
        Entry entry = id == null ? null : byId.get(id.toUpperCase(Locale.ROOT));
        return entry == null ? null : entry.name();
    }

    public static ItemStack resolve(String id) {
        Entry entry = byId.get(id.toUpperCase(Locale.ROOT));
        Minecraft client = Minecraft.getInstance();
        if (entry == null || client.level == null) return ItemStack.EMPTY;
        return icons.computeIfAbsent(entry.id(), ignored -> {
            try {
                JsonObject src = entry.data();
                JsonObject item = new JsonObject();
                item.add("id", src.get("id"));
                JsonObject parts = new JsonObject();
                JsonObject existing = src.getAsJsonObject("components");
                for (String key : List.of("minecraft:custom_data", "minecraft:custom_name", "minecraft:profile", "minecraft:custom_model_data", "minecraft:item_model", "minecraft:dyed_color")) {
                    if (existing.has(key)) parts.add(key, existing.get(key));
                }
                item.add("components", parts);
                return ItemStack.CODEC.parse(client.level.registryAccess().createSerializationContext(JsonOps.INSTANCE), item).result().orElse(ItemStack.EMPTY);
            } catch (RuntimeException ex) { return ItemStack.EMPTY; }
        }).copy();
    }
}
