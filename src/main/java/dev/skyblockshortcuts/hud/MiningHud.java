package dev.skyblockshortcuts.hud;

import dev.skyblockshortcuts.config.ShortcutConfig;
import dev.skyblockshortcuts.ui.HudLayoutScreen;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.tags.ItemTags;
import net.minecraft.world.item.ItemStack;
import java.util.Locale;
import java.util.regex.Pattern;

/** Tracks server messages and the held mining tool's lore; never sends input to the server. */
public final class MiningHud {
    private static final int WIDTH = 170, HEIGHT = 12;
    private static final Pattern ABILITY = Pattern.compile("(?i)(?:Pickaxe\\s+)?Ability:\\s*(.+?)\\s+RIGHT CLICK");
    private static final Pattern COOLDOWN = Pattern.compile("(?i)Cooldown:\\s*(\\d+(?:\\.\\d+)?)\\s*([smh])");
    private static final Pattern USED = Pattern.compile("^You used your (.+?) Pickaxe Ability!$");
    private static final Pattern SELECTED = Pattern.compile("^You selected (.+?) as your Pickaxe Ability\\.$");
    private static final Pattern READY = Pattern.compile("^(.+?) is now available!$");
    private static String name, lastUsedName, alertName;
    private static long endMillis, startedMillis, alertUntil, selectedUntil;
    private static boolean active, ready;
    private static Object connection;

    private MiningHud() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath("skyblockshortcuts", "mining_hud"), (g, tick) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || !isHypixel(mc) || mc.gui.screen() instanceof HudLayoutScreen) return;
            if (isMiningTool(mc.player.getMainHandItem())) {
                if (ShortcutConfig.get().miningHudEnabled) draw(g, x(g.guiWidth()), y(g.guiHeight()), false);
                if (ShortcutConfig.get().miningRingEnabled) drawCooldownRing(g);
            }
            if (ShortcutConfig.get().miningReadyAlert && System.currentTimeMillis() < alertUntil) {
                g.pose().pushMatrix(); g.pose().translate(g.guiWidth() / 2.0f, g.guiHeight() / 2.0f - 35); g.pose().scale(2.0f);
                g.centeredText(mc.font, Component.translatable("skyblockshortcuts.mining.ready_title", alertName), 0, 0, 0xFFFFD45A);
                g.pose().popMatrix();
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            Minecraft mc = Minecraft.getInstance();
            if (overlay || !isHypixel(mc)) return;
            String text = message.getString().replaceAll("§.", "").trim();
            var selected = SELECTED.matcher(text);
            var used = USED.matcher(text);
            var available = READY.matcher(text);
            if (selected.matches()) {
                name = selected.group(1); selectedUntil = System.currentTimeMillis() + 5000;
            }
            else if (used.matches()) {
                name = used.group(1); lastUsedName = name; active = true; ready = false;
                startedMillis = System.currentTimeMillis(); selectedUntil = 0;
                ItemStack held = mc.player == null ? ItemStack.EMPTY : mc.player.getMainHandItem();
                String heldAbility = loreAbility(held);
                long duration = heldAbility != null && heldAbility.equalsIgnoreCase(name) ? loreCooldown(held) : 0;
                endMillis = duration > 0 ? startedMillis + duration : 0;
            } else if (!ShortcutConfig.get().miningReadyFromTimer && available.matches() && (available.group(1).equalsIgnoreCase(name) || available.group(1).equalsIgnoreCase(lastUsedName))) {
                markReady(mc, available.group(1));
            }
        });
    }

    private static void markReady(Minecraft mc, String ability) {
        boolean notify = !ready;
        active = false; ready = true; endMillis = 0;
        if (notify && ShortcutConfig.get().miningReadyAlert) {
            alertName = ability;
            alertUntil = System.currentTimeMillis() + 2500;
            mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f));
        }
    }

    private static boolean isHypixel(Minecraft mc) {
        var server = mc.getCurrentServer();
        if (server == null) return false;
        String host = server.ip.toLowerCase(Locale.ROOT).split(":", 2)[0];
        return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
    }
    private static boolean isMiningTool(ItemStack stack) {
        if (stack.is(ItemTags.PICKAXES)) return true;
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return false;
        var tag = data.copyTag();
        String id = tag.getString("id").orElse(tag.getCompoundOrEmpty("ExtraAttributes").getString("id").orElse(""));
        return id.toUpperCase(Locale.ROOT).contains("DRILL");
    }
    private static String loreAbility(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        if (lore == null) return null;
        for (var line : lore.lines()) {
            var match = ABILITY.matcher(line.getString().replaceAll("§.", ""));
            if (match.find()) return match.group(1).trim();
        }
        return null;
    }
    private static long loreCooldown(ItemStack stack) {
        var lore = stack.get(DataComponents.LORE);
        if (lore == null) return 0;
        boolean abilityFound = false;
        for (var line : lore.lines()) {
            String text = line.getString().replaceAll("§.", "");
            if (ABILITY.matcher(text).find()) { abilityFound = true; continue; }
            if (!abilityFound) continue;
            var match = COOLDOWN.matcher(text);
            if (match.find()) {
                double number = Double.parseDouble(match.group(1));
                return (long)(number * switch (match.group(2).toLowerCase(Locale.ROOT)) { case "h" -> 3_600_000; case "m" -> 60_000; default -> 1_000; });
            }
        }
        return 0;
    }
    public static void tick(Minecraft mc) {
        if (mc.getConnection() != connection) { connection = mc.getConnection(); name = null; lastUsedName = null; alertName = null; active = false; ready = false; startedMillis = 0; endMillis = 0; alertUntil = 0; selectedUntil = 0; }
        if (mc.player == null || !isHypixel(mc)) return;
        ItemStack held = mc.player.getMainHandItem();
        if (isMiningTool(held)) {
            String found = loreAbility(held);
            if (found != null && (System.currentTimeMillis() >= selectedUntil || found.equalsIgnoreCase(name))) {
                name = found;
                selectedUntil = 0;
                if (active && endMillis == 0 && found.equalsIgnoreCase(lastUsedName)) {
                    long duration = loreCooldown(held);
                    endMillis = duration > 0 ? startedMillis + duration : 0;
                }
            }
        }
        if (ShortcutConfig.get().miningReadyFromTimer && active && endMillis > 0 && System.currentTimeMillis() >= endMillis) {
            markReady(mc, lastUsedName);
        }
    }
    public static double scale() { double s = ShortcutConfig.get().miningHudScale; return Double.isFinite(s) ? Math.max(0.5, Math.min(2.5, s)) : 1; }
    public static int scaledWidth() { return (int)Math.ceil(WIDTH * scale()); }
    public static int scaledHeight() { return (int)Math.ceil(HEIGHT * scale()); }
    public static int x(int width) { return Math.max(0, Math.min(width - scaledWidth(), (int)(ShortcutConfig.get().miningHudX * width))); }
    public static int y(int height) { return Math.max(0, Math.min(height - scaledHeight(), (int)(ShortcutConfig.get().miningHudY * height))); }
    public static void move(int x, int y, int width, int height) {
        ShortcutConfig.get().miningHudX = Math.max(0, Math.min(Math.max(0, width - scaledWidth()), x)) / (double)Math.max(1, width);
        ShortcutConfig.get().miningHudY = Math.max(0, Math.min(Math.max(0, height - scaledHeight()), y)) / (double)Math.max(1, height);
    }
    public static void resize(double step, int mouseX, int mouseY, int width, int height) {
        double old = scale(); int ox = x(width), oy = y(height);
        double next = Math.max(0.5, Math.min(2.5, Math.round((old + step * 0.1) * 10.0) / 10.0));
        ShortcutConfig.get().miningHudScale = next;
        move((int)Math.round(mouseX - (mouseX - ox) * next / old), (int)Math.round(mouseY - (mouseY - oy) * next / old), width, height);
    }
    /** A hollow, three-pixel-thick clockwise arc around the crosshair. */
    private static void drawCooldownRing(GuiGraphicsExtractor g) {
        double progress;
        if (ready) progress = 1.0;
        else if (active && endMillis > startedMillis) {
            progress = Math.max(0.0, Math.min(1.0, (System.currentTimeMillis() - startedMillis) / (double)(endMillis - startedMillis)));
        } else return;
        if (progress <= 0) return;
        int centerX = g.guiWidth() / 2, centerY = g.guiHeight() / 2;
        int color = ready ? 0xFF55FF55 : 0xFFFF5555;
        for (int dy = -14; dy <= 14; dy++) {
            for (int dx = -14; dx <= 14; dx++) {
                int distanceSquared = dx * dx + dy * dy;
                if (distanceSquared > 14 * 14 || distanceSquared < 11 * 11) continue;
                double angle = Math.atan2(dx, -dy);
                if (angle < 0) angle += 2 * Math.PI;
                if (angle <= progress * 2 * Math.PI) g.fill(centerX + dx, centerY + dy, centerX + dx + 1, centerY + dy + 1, color);
            }
        }
    }
    public static void draw(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        g.pose().pushMatrix(); g.pose().translate(x, y); g.pose().scale((float)scale());
        if (preview) { g.fill(-2, -2, WIDTH, HEIGHT, 0x88000000); g.outline(-2, -2, WIDTH + 2, HEIGHT + 2, 0xFFFFFFFF); }
        String label = name == null ? (preview ? "Mining Speed Boost" : "Pickaxe Ability") : name;
        String value;
        if (preview) value = "~01:20";
        else if (ready) value = Component.translatable("skyblockshortcuts.mining.ready").getString();
        else if (active && endMillis > System.currentTimeMillis()) {
            long seconds = (endMillis - System.currentTimeMillis() + 999) / 1000;
            value = String.format(Locale.ROOT, "~%02d:%02d", seconds / 60, seconds % 60);
        } else value = Component.translatable("skyblockshortcuts.mining.unknown").getString();
        int color = preview || active ? 0xFFFF5555 : ready ? 0xFF55FF55 : 0xFFAAAAAA;
        g.text(mc.font, Component.literal(label + ": " + value), 0, 0, color);
        g.pose().popMatrix();
    }
}
