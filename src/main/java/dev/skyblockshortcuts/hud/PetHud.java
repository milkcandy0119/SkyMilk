package dev.skyblockshortcuts.hud;

import dev.skyblockshortcuts.config.ShortcutConfig;
import net.fabricmc.fabric.api.client.message.v1.ClientReceiveMessageEvents;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import java.util.Locale;
import java.util.regex.Pattern;

/** Reads the selected pet only from the server-provided Pets menu; never sends commands. */
public final class PetHud {
    public static final int WIDTH = 180, HEIGHT = 52;
    private static Snapshot current;
    private static Object previousLevel;
    private static long lastReadAt;
    private static final Pattern SUMMON = Pattern.compile("^(?:You summoned your |Autopet equipped your )(\\[Lvl \\d+\\] .+?)!(?: VIEW RULE)?$");
    private record Snapshot(ItemStack icon, Component name, String item, String progress, String amount) {}
    private PetHud() {}

    public static void register() {
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath("skyblockshortcuts", "pet_hud"), (graphics, tick) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.level != null && client.gui.screen() == null && ShortcutConfig.get().petHudEnabled && isHypixel(client)) {
                draw(graphics, x(graphics.guiWidth()), y(graphics.guiHeight()), false);
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !isHypixel(Minecraft.getInstance())) return;
            String text = message.getString().trim();
            var summon = SUMMON.matcher(text);
            if (summon.matches()) {
                String name = summon.group(1);
                // A matching name does not prove this is the same pet or item.
                current = new Snapshot(new ItemStack(Items.PLAYER_HEAD), Component.literal(name), null, null, null);
                lastReadAt = System.currentTimeMillis();
            } else if (text.startsWith("You despawned your ")) current = null;
        });
    }

    private static boolean isHypixel(Minecraft client) {
        var server = client.getCurrentServer();
        if (server == null) return false;
        String host = server.ip.toLowerCase(Locale.ROOT).split(":", 2)[0];
        return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
    }

    public static void tick(Minecraft client) {
        if (client.level != previousLevel) { current = null; previousLevel = client.level; }
        if (!isHypixel(client) || !(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return;
        String title = screen.getTitle().getString();
        if (!PetMenuParser.isPetsMenu(title)) return;
        for (var slot : screen.getMenu().slots) {
            if (client.player != null && slot.container == client.player.getInventory()) continue;
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            var lore = stack.get(DataComponents.LORE);
            if (lore == null) continue;
            var details = PetMenuParser.parse(stack.getHoverName().getString(), lore.lines().stream().map(Component::getString).toList());
            if (details == null) continue;
            current = new Snapshot(stack.copy(), stack.getHoverName().copy(), details.item(), details.progress(), details.amount());
            lastReadAt = System.currentTimeMillis();
            break;
        }
    }

    public static int x(int width) { return Math.max(0, Math.min(width - WIDTH, (int)(ShortcutConfig.get().petHudX * width))); }
    public static int y(int height) { return Math.max(0, Math.min(height - HEIGHT, (int)(ShortcutConfig.get().petHudY * height))); }
    public static void move(int x, int y, int width, int height) {
        ShortcutConfig.get().petHudX = Math.max(0, Math.min(Math.max(0, width - WIDTH), x)) / (double)Math.max(1, width);
        ShortcutConfig.get().petHudY = Math.max(0, Math.min(Math.max(0, height - HEIGHT), y)) / (double)Math.max(1, height);
    }
    public static void draw(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        Snapshot pet = current;
        if (pet != null && System.currentTimeMillis() - lastReadAt > 300_000) { current = null; pet = null; }
        if (preview) { g.fill(x - 2, y - 2, x + WIDTH, y + HEIGHT, 0x88000000); g.outline(x - 2, y - 2, WIDTH + 2, HEIGHT + 2, 0xFFFFFFFF); }
        if (pet == null) {
            g.item(new ItemStack(Items.PLAYER_HEAD), x, y + 2);
            g.text(mc.font, Component.translatable("skyblockshortcuts.pet.no_data"), x + 21, y, 0xFFFFFFFF);
            g.text(mc.font, Component.translatable("skyblockshortcuts.pet.open_menu"), x + 21, y + 10, 0xFFAAAAAA);
            return;
        }
        g.item(pet.icon(), x, y + 2);
        g.text(mc.font, pet.name(), x + 21, y, 0xFFFFFFFF);
        g.text(mc.font, Component.translatable("skyblockshortcuts.pet.item", pet.item() == null ? "—" : pet.item()), x + 21, y + 10, 0xFFAAAAAA);
        g.text(mc.font, pet.progress() == null ? Component.translatable("skyblockshortcuts.pet.unknown") : Component.literal(pet.progress()), x + 21, y + 20, 0xFFAAAAAA);
        if (pet.amount() != null) g.text(mc.font, pet.amount(), x + 21, y + 30, 0xFFAAAAAA);
        g.text(mc.font, Component.translatable("skyblockshortcuts.pet.snapshot"), x + 21, y + 40, 0xFF777777);
    }
}
