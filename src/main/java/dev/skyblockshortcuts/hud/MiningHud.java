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
    private static String name;
    private static long endMillis, alertUntil;
    private static boolean active, ready;
    private static Object connection;

    private MiningHud() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath("skyblockshortcuts", "mining_hud"), (g, tick) -> {
            Minecraft mc = Minecraft.getInstance();
            if (mc.player == null || mc.level == null || !isHypixel(mc) || mc.gui.screen() instanceof HudLayoutScreen) return;
            if (ShortcutConfig.get().miningHudEnabled && isMiningTool(mc.player.getMainHandItem())) draw(g, x(g.guiWidth()), y(g.guiHeight()), false);
            if (ShortcutConfig.get().miningReadyAlert && System.currentTimeMillis() < alertUntil) {
                g.pose().pushMatrix(); g.pose().translate(g.guiWidth() / 2.0f, g.guiHeight() / 2.0f - 35); g.pose().scale(2.0f);
                g.centeredText(mc.font, Component.translatable("skyblockshortcuts.mining.ready_title", name == null ? "Pickaxe Ability" : name), 0, 0, 0xFFFFD45A);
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
            if (selected.matches()) { name = selected.group(1); }
            else if (used.matches()) {
                name = used.group(1); active = true; ready = false;
                long duration = mc.player == null ? 0 : loreCooldown(mc.player.getMainHandItem());
                endMillis = duration > 0 ? System.currentTimeMillis() + duration : 0;
            } else if (available.matches() && name != null && available.group(1).equalsIgnoreCase(name)) {
                boolean notify = !ready;
                active = false; ready = true; endMillis = 0;
                if (notify && ShortcutConfig.get().miningReadyAlert) {
                    alertUntil = System.currentTimeMillis() + 2500;
                    mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.NOTE_BLOCK_PLING.value(), 1.0f));
                }
            }
        });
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
        if (mc.getConnection() != connection) { connection = mc.getConnection(); name = null; active = false; ready = false; endMillis = 0; alertUntil = 0; }
        if (mc.player == null || !isHypixel(mc)) return;
        ItemStack held = mc.player.getMainHandItem();
        if (isMiningTool(held)) {
            String found = loreAbility(held);
            if (found != null) name = found;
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
        g.text(mc.font, Component.literal(label + ": " + value), 0, 0, 0xFFFFFFFF);
        g.pose().popMatrix();
    }
}
