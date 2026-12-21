package dev.skyblockshortcuts;

import dev.skyblockshortcuts.config.ShortcutConfig;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Component;
import java.net.URI;
import java.net.HttpURLConnection;
import java.nio.charset.StandardCharsets;

/** Performs one bounded, asynchronous release check per game launch. */
public final class UpdateChecker {
    private static final URI RELEASE_API = URI.create("https://api.github.com/repos/milkcandy0119/SkyMilk/releases/latest");
    private static volatile UpdateRelease pending;
    private static boolean started;
    private UpdateChecker() {}

    public static void start() {
        if (started || !ShortcutConfig.get().updateNotifications) return;
        started = true;
        String installed = FabricLoader.getInstance().getModContainer(SkyBlockShortcutsClient.MOD_ID)
                .map(container -> container.getMetadata().getVersion().getFriendlyString()).orElse("");
        Thread thread = new Thread(() -> check(installed), "skymilk-update-check");
        thread.setDaemon(true);
        thread.start();
    }

    private static void check(String installed) {
        HttpURLConnection connection = null;
        try {
            connection = (HttpURLConnection) RELEASE_API.toURL().openConnection();
            connection.setConnectTimeout(5000);
            connection.setReadTimeout(8000);
            connection.setInstanceFollowRedirects(false);
            connection.setRequestProperty("Accept", "application/vnd.github+json");
            connection.setRequestProperty("User-Agent", "skymilk-update-check");
            if (connection.getResponseCode() != HttpURLConnection.HTTP_OK) return;
            byte[] bytes;
            try (var stream = connection.getInputStream()) { bytes = stream.readNBytes(65537); }
            if (bytes.length > 65536) return;
            pending = UpdateRelease.parse(new String(bytes, StandardCharsets.UTF_8), installed);
        } catch (Exception exception) {
            SkyBlockShortcutsClient.LOGGER.fine("Update check failed: " + exception.getClass().getSimpleName());
        } finally {
            if (connection != null) connection.disconnect();
        }
    }

    public static void tick(Minecraft client) {
        if (!ShortcutConfig.get().updateNotifications) { pending = null; return; }
        UpdateRelease release = pending;
        if (release == null || client.player == null || client.level == null) return;
        pending = null;
        Component link = Component.translatable("skyblockshortcuts.update.link")
                .withStyle(style -> style.withColor(ChatFormatting.AQUA).withUnderlined(true).withClickEvent(new ClickEvent.OpenUrl(release.url())));
        Component notice = Component.literal("\n===============================\n")
                .append(Component.translatable("skyblockshortcuts.update.available", release.version()))
                .append(link)
                .append("\n===============================\n");
        client.player.sendSystemMessage(notice);
    }
}
