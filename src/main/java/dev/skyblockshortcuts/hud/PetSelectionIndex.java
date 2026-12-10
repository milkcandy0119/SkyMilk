package dev.skyblockshortcuts.hud;

import java.util.LinkedHashMap;
import java.util.Locale;
import java.util.Map;

/** Session-only pet lookup. Never guesses when multiple pets have the same type. */
public final class PetSelectionIndex<T> {
    private record Entry<T>(String type, T value) {}
    private final Map<String, Entry<T>> byId = new LinkedHashMap<>();
    public void clear() { byId.clear(); }
    public void put(String id, String type, T value) {
        if (id == null || id.isBlank() || type == null || type.isBlank() || value == null) return;
        if (!byId.containsKey(id) && byId.size() >= 256) byId.remove(byId.keySet().iterator().next());
        byId.put(id, new Entry<>(normalize(type), value));
    }
    public T byId(String id, String expectedType) {
        Entry<T> entry = id == null ? null : byId.get(id);
        return entry != null && entry.type().equals(normalize(expectedType)) ? entry.value() : null;
    }
    public String uniqueId(String type) {
        String key = normalize(type);
        if (key.isEmpty()) return null;
        String match = null;
        for (var entry : byId.entrySet()) {
            if (!entry.getValue().type().equals(key)) continue;
            if (match != null) return null;
            match = entry.getKey();
        }
        return match;
    }
    public T unique(String type) { return byId(uniqueId(type), type); }
    private static String normalize(String value) {
        if (value == null) return "";
        return PetMenuParser.identity(value).replaceFirst("^\\[lvl \\d+\\]\\s*", "").replaceFirst("^(?:\\[[^\\]]{1,24}\\]\\s*)+", "").replace('_', ' ').replaceAll("\\s+", " ").trim().toLowerCase(Locale.ROOT);
    }
}
