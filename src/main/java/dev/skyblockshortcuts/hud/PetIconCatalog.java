package dev.skyblockshortcuts.hud;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.mojang.serialization.JsonOps;
import net.minecraft.client.Minecraft;
import net.minecraft.world.item.ItemStack;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Map;
import java.util.HashMap;
import java.util.concurrent.CompletableFuture;

/** Optional base pet portraits from the locally installed SkyBlock repository. */
final class PetIconCatalog {
    private static volatile Map<String, JsonObject> byName = Map.of();
    private static boolean started;
    private PetIconCatalog() {}
    static synchronized void load() {
        if (started) return;
        started = true;
        Path path = Minecraft.getInstance().gameDirectory.toPath().resolve("skyblock-repo-cache/pets.min.json");
        CompletableFuture.runAsync(() -> {
            if (!Files.isRegularFile(path)) return;
            try (var reader = Files.newBufferedReader(path)) {
                var root = JsonParser.parseReader(reader).getAsJsonObject();
                Map<String, JsonObject> result = new HashMap<>();
                for (var entry : root.entrySet()) {
                    var pet = entry.getValue().getAsJsonObject();
                    if (pet.has("name") && pet.has("tiers")) result.put(pet.get("name").getAsString().toLowerCase(Locale.ROOT), pet);
                }
                byName = Map.copyOf(result);
            } catch (Exception ignored) { byName = Map.of(); }
        });
    }
    static ItemStack resolve(String displayName) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.level == null || displayName == null) return ItemStack.EMPTY;
        String name = PetMenuParser.plain(displayName).replaceFirst("^\\[Lvl \\d+\\]\\s*", "").trim().toLowerCase(Locale.ROOT);
        JsonObject pet = byName.get(name);
        if (pet == null) return ItemStack.EMPTY;
        try {
            JsonObject tiers = pet.getAsJsonObject("tiers");
            for (var tier : tiers.entrySet()) {
                JsonObject data = tier.getValue().getAsJsonObject();
                if (!data.has("item")) continue;
                JsonObject source = data.getAsJsonObject("item"), components = source.getAsJsonObject("components");
                JsonObject result = new JsonObject(), part = new JsonObject();
                result.add("id", source.get("id"));
                for (String key : new String[]{"minecraft:profile", "minecraft:item_model", "minecraft:custom_model_data"}) if (components.has(key)) part.add(key, components.get(key));
                result.add("components", part);
                var stack = ItemStack.CODEC.parse(mc.level.registryAccess().createSerializationContext(JsonOps.INSTANCE), result).result().orElse(ItemStack.EMPTY);
                if (!stack.isEmpty()) return stack;
            }
        } catch (RuntimeException ignored) { }
        return ItemStack.EMPTY;
    }
}
