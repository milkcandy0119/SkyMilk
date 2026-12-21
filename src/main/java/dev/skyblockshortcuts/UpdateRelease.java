package dev.skyblockshortcuts;

import com.google.gson.JsonParser;
import net.fabricmc.loader.api.SemanticVersion;
import java.net.URI;

/** Parses only stable GitHub releases and constructs a link to this project's repository. */
public record UpdateRelease(String version, URI url) {
    public static UpdateRelease parse(String json, String installed) {
        try {
            var object = JsonParser.parseString(json).getAsJsonObject();
            if (!object.has("tag_name") || object.get("tag_name").isJsonNull()) return null;
            if ((object.has("draft") && object.get("draft").getAsBoolean())
                    || (object.has("prerelease") && object.get("prerelease").getAsBoolean())) return null;
            String tag = object.get("tag_name").getAsString();
            if (!tag.matches("v?[0-9]+\\.[0-9]+\\.[0-9]+")) return null;
            String latest = tag.startsWith("v") ? tag.substring(1) : tag;
            String current = installed.startsWith("v") ? installed.substring(1) : installed;
            if (SemanticVersion.parse(latest).compareTo(SemanticVersion.parse(current)) <= 0) return null;
            return new UpdateRelease(latest, URI.create("https://github.com/milkcandy0119/SkyMilk/releases/tag/" + tag));
        } catch (Exception ignored) {
            return null;
        }
    }
}
