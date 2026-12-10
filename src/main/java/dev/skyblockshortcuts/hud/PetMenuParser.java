package dev.skyblockshortcuts.hud;

import java.util.List;
import java.util.regex.Pattern;

/** Parses only explicit Pets-menu text; unavailable fields are left unknown. */
public final class PetMenuParser {
    private static final Pattern PET_NAME = Pattern.compile("^\\[Lvl \\d+\\] .+");
    public record Details(String item, String progress, String amount) {}
    private PetMenuParser() {}
    public static boolean isPetsMenu(String title) {
        return title.matches("(?i)^(?:\\(\\d+\\s*/\\s*\\d+\\)\\s*)?Pets(?:\\s*\\(\\d+\\s*/\\s*\\d+\\))?$");
    }
    public static String identity(String text) {
        if (text == null) return "";
        return plain(text).replaceAll("[\\p{Cf}]", "").replaceAll("[\\s✦✧★☆]+$", "").trim().replaceAll("\\s+", " ").toLowerCase(java.util.Locale.ROOT);
    }
    public static boolean samePet(String first, String second) {
        String key = identity(first);
        return !key.isEmpty() && key.equals(identity(second));
    }
    public static String plain(String text) { return text.replaceAll("(?i)§[0-9A-FK-OR]", ""); }
    public static Details parse(String name, List<String> lore) { return parse(name, lore, null); }
    public static Details parse(String name, List<String> lore, Boolean active) {
        name = plain(name).trim();
        lore = lore.stream().map(PetMenuParser::plain).toList();
        if (!PET_NAME.matcher(name).matches()) return null;
        boolean selectedInLore = lore.stream().anyMatch(line -> line.contains("to despawn!"));
        if (!Boolean.TRUE.equals(active) && !selectedInLore) return null;
        return details(lore);
    }
    public static Details details(List<String> lore) {
        lore = lore.stream().map(PetMenuParser::plain).toList();
        String item = null, progress = null, amount = null;
        for (int i = 0; i < lore.size(); i++) {
            String line = lore.get(i).trim();
            int heldAt = line.indexOf("Held Item:");
            if (heldAt >= 0) {
                String value = line.substring(heldAt + "Held Item:".length()).trim();
                value = value.replaceFirst("[\\s\\-–—]+$", "").trim();
                if (!value.isEmpty()) item = value;
            }
            if (line.startsWith("Progress to Level ")) {
                progress = line;
                if (i + 1 < lore.size()) {
                    String next = lore.get(i + 1).trim();
                    if (next.contains("/")) amount = next.replaceAll("^[^0-9]*", "");
                }
            }
            if (line.contains("MAX LEVEL")) progress = "MAX LEVEL";
        }
        return new Details(item, progress, amount);
    }
}
