package dev.skyblockshortcuts.hud;

import java.util.List;
import java.util.regex.Pattern;

/** Reads the Pet section already supplied in the player's tab list. */
public final class PetTabParser {
    private static final Pattern PET = Pattern.compile("^\\[Lvl (\\d{1,3})\\] (.+)$");
    private static final Pattern XP = Pattern.compile("^([\\d,.]+[kKmMbB]?\\s*/\\s*[\\d,.]+[kKmMbB]?\\s*XP(?:\\s*\\([^)]*\\))?).*$");
    public record Info(String name, String item, String progress) {}
    private PetTabParser() {}
    public static boolean noActivePet(List<String> lines) {
        for (int i = 0; i + 1 < lines.size(); i++) {
            if (PetMenuParser.plain(lines.get(i)).trim().equalsIgnoreCase("Pet:")) {
                return PetMenuParser.plain(lines.get(i + 1)).trim().equalsIgnoreCase("No pet active");
            }
        }
        return false;
    }
    public static Info parse(List<String> lines) {
        int start = -1;
        for (int i = 0; i < lines.size(); i++) if (PetMenuParser.plain(lines.get(i)).trim().equalsIgnoreCase("Pet:")) { start = i + 1; break; }
        if (start < 0) return null;
        String name = null, item = null, progress = null;
        for (int i = start; i < lines.size() && i < start + 8; i++) {
            String line = PetMenuParser.plain(lines.get(i)).trim();
            if (line.isEmpty() || line.endsWith(":")) break;
            if (PET.matcher(line).matches()) { name = line; continue; }
            var xp = XP.matcher(line);
            if (xp.matches()) { progress = xp.group(1); continue; }
            if (line.equalsIgnoreCase("MAX LEVEL")) { progress = "MAX LEVEL"; continue; }
            if (item == null && !line.startsWith("+")) item = line;
        }
        return name == null ? null : new Info(name, item, progress);
    }
}
