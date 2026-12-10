package dev.skyblockshortcuts.hud;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import java.util.Optional;
import java.util.concurrent.atomic.AtomicInteger;

/** Keeps server-provided text styles when selecting part of a chat or tab component. */
public final class PetNameStyle {
    private PetNameStyle() {}

    public static Component slice(Component source, String text) {
        if (source == null || text == null || text.isEmpty()) return Component.literal(text == null ? "" : text);
        int start = source.getString().indexOf(text);
        if (start < 0) return Component.literal(text);
        int end = start + text.length();
        AtomicInteger position = new AtomicInteger();
        MutableComponent result = Component.empty();
        source.visit((style, part) -> {
            int partStart = position.getAndAdd(part.length());
            int from = Math.max(0, start - partStart), to = Math.min(part.length(), end - partStart);
            if (from < to) result.append(Component.literal(part.substring(from, to)).setStyle(style));
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }

    public static Component trimmed(Component source) {
        String content = source.getString();
        return slice(source, content.trim());
    }

    public static boolean hasColor(Component source) {
        if (source == null) return false;
        boolean[] found = {false};
        source.visit((style, text) -> {
            if (style.getColor() != null || text.matches("(?s).*§[0-9a-fA-F].*")) found[0] = true;
            return Optional.empty();
        }, Style.EMPTY);
        return found[0];
    }
}
