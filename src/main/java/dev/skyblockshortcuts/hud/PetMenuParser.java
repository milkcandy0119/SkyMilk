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
    public static Details parse(String name, List<String> lore) {
        if (!PET_NAME.matcher(name).matches() || lore.stream().noneMatch(line -> line.contains("Click to despawn!") || line.contains("to despawn!"))) return null;
        String item = null, progress = null, amount = null;
        for (int i = 0; i < lore.size(); i++) {
            String line = lore.get(i).trim();
            if (line.startsWith("Held Item: ")) item = line.substring("Held Item: ".length());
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
