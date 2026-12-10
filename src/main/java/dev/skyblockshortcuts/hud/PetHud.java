package dev.skyblockshortcuts.hud;

import dev.skyblockshortcuts.config.ShortcutConfig;
import com.mojang.blaze3d.platform.InputConstants;
import dev.skyblockshortcuts.mixin.ContainerScreenAccessor;
import net.fabricmc.fabric.api.client.screen.v1.ScreenEvents;
import net.fabricmc.fabric.api.client.screen.v1.ScreenMouseEvents;
import dev.skyblockshortcuts.SkyBlockItemCatalog;
import dev.skyblockshortcuts.ui.HudLayoutScreen;
import com.google.gson.JsonParser;
import net.minecraft.client.multiplayer.PlayerInfo;
import net.minecraft.world.scores.PlayerTeam;
import net.minecraft.world.level.GameType;
import java.util.Comparator;
import java.util.List;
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

/** Uses server-provided pet menu, tab list and chat data without sending commands. */
public final class PetHud {
    public static final int WIDTH = 180, HEIGHT = 41;
    private static Snapshot current;
    private static Object previousLevel;
    private static Object previousConnection;
    private static String previousProfile;
    private static final PetSelectionIndex<Snapshot> PETS = new PetSelectionIndex<>();
    private static String pendingId;
    private static String activePetId;
    private static long pendingUntil;
    private static long awaitTabUntil;
    private static long lastMenuReadAt;
    private static long lastReadAt;
    private static long lastTabReadAt;
    private static Object diagnosticScreen;
    private static int diagnosticTicks;
    private static boolean diagnosticEmitted;
    private static boolean lastTabMatched;
    private static final Pattern SUMMON = Pattern.compile("^(?:You summoned your |Autopet equipped your )(\\[Lvl \\d+\\] .+?)!(?: VIEW RULE)?$");
    private record Snapshot(ItemStack icon, Component name, String item, String progress, String amount, boolean live) {}
    private PetHud() {}

    public static void register() {
        PetIconCatalog.load();
        ScreenEvents.AFTER_INIT.register((client, screen, width, height) -> {
            if (!(screen instanceof AbstractContainerScreen<?> container) || !isHypixel(client)
                    || !PetMenuParser.isPetsMenu(PetMenuParser.plain(screen.getTitle().getString()))) return;
            ScreenMouseEvents.allowMouseClick(screen).register((s, event) -> {
                if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) return true;
                var pos = (ContainerScreenAccessor)container;
                for (var slot : container.getMenu().slots) {
                    if (client.player != null && slot.container == client.player.getInventory()) continue;
                    int x = pos.skyblockshortcuts$getLeft() + slot.x, y = pos.skyblockshortcuts$getTop() + slot.y;
                    if (!slot.isActive() || event.x() < x || event.x() >= x + 16 || event.y() < y || event.y() >= y + 16) continue;
                    PetMetadata meta = metadata(slot.getItem());
                    if (meta.uuid() != null && meta.type() != null) {
                        cachePet(slot.getItem(), meta);
                        pendingId = meta.uuid(); pendingUntil = System.currentTimeMillis() + 5000;
                    }
                    break;
                }
                return true;
            });
        });
        HudElementRegistry.attachElementAfter(VanillaHudElements.HOTBAR,
                Identifier.fromNamespaceAndPath("skyblockshortcuts", "pet_hud"), (graphics, tick) -> {
            Minecraft client = Minecraft.getInstance();
            if (client.player != null && client.level != null && !(client.gui.screen() instanceof HudLayoutScreen) && ShortcutConfig.get().petHudEnabled && isHypixel(client)) {
                draw(graphics, x(graphics.guiWidth()), y(graphics.guiHeight()), false);
            }
        });
        ClientReceiveMessageEvents.GAME.register((message, overlay) -> {
            if (overlay || !isHypixel(Minecraft.getInstance())) return;
            String text = PetMenuParser.plain(message.getString()).trim();
            var summon = SUMMON.matcher(text);
            if (summon.matches()) {
                String name = summon.group(1);
                String selectedId = System.currentTimeMillis() <= pendingUntil && PETS.byId(pendingId, name) != null ? pendingId : PETS.uniqueId(name);
                Snapshot known = PETS.byId(selectedId, name);
                activePetId = selectedId;
                awaitTabUntil = System.currentTimeMillis() + 2000;
                Component displayName = PetNameStyle.slice(message, name);
                if (!PetNameStyle.hasColor(displayName) && known != null && PetNameStyle.hasColor(known.name())) displayName = known.name();
                if (!PetNameStyle.hasColor(displayName)) displayName = displayName.copy().withStyle(net.minecraft.ChatFormatting.GRAY);
                current = known == null
                        ? new Snapshot(new ItemStack(Items.PLAYER_HEAD), displayName, null, null, null, false)
                        : new Snapshot(known.icon(), displayName, known.item(), known.progress(), known.amount(), false);
                pendingId = null;
                lastReadAt = System.currentTimeMillis();
            } else if (text.startsWith("You despawned your ")) { current = null; activePetId = null; }
            else if (current != null && text.startsWith("Your pet is now holding ") && text.endsWith(".")) {
                current = new Snapshot(current.icon(), current.name(), text.substring("Your pet is now holding ".length(), text.length() - 1), current.progress(), current.amount(), current.live());
                PETS.put(activePetId, current.name().getString(), current);
            } else if (current != null && text.matches("Your .+ leveled up to level \\d+!")) {
                var match = Pattern.compile("^Your (.+) leveled up to level (\\d+)!$").matcher(text);
                if (match.matches() && PetMenuParser.plain(current.name().getString()).replaceFirst("^\\[Lvl \\d+\\] ", "").equalsIgnoreCase(match.group(1))) {
                    Component displayName = Component.literal("[Lvl " + match.group(2) + "] ").withStyle(net.minecraft.ChatFormatting.GRAY)
                            .append(PetNameStyle.slice(message, match.group(1)));
                    current = new Snapshot(current.icon(), displayName, current.item(), null, null, false);
                }
            }
        });
    }

    private static boolean isHypixel(Minecraft client) {
        var server = client.getCurrentServer();
        if (server == null) return false;
        String host = server.ip.toLowerCase(Locale.ROOT).split(":", 2)[0];
        return host.equals("hypixel.net") || host.endsWith(".hypixel.net");
    }

    public static void tick(Minecraft client) {
        if (client.getConnection() != previousConnection) {
            PETS.clear(); current = null; pendingId = null; activePetId = null; previousProfile = null; previousConnection = client.getConnection();
        }
        if (client.level != previousLevel) { current = null; previousLevel = client.level; }
        if (!isHypixel(client)) return;
        if (System.currentTimeMillis() - lastTabReadAt >= 100) { lastTabReadAt = System.currentTimeMillis(); readTab(client); }
        if (!(client.gui.screen() instanceof AbstractContainerScreen<?> screen)) return;
        String title = PetMenuParser.plain(screen.getTitle().getString());
        if (diagnosticScreen != screen) { diagnosticScreen = screen; diagnosticTicks = 0; diagnosticEmitted = false; }
        boolean petsMenu = PetMenuParser.isPetsMenu(title);
        if (title.toLowerCase(Locale.ROOT).contains("pet") && !diagnosticEmitted && ++diagnosticTicks >= 20) {
            diagnosticEmitted = true;
            logMenuDiagnostics(screen, petsMenu);
        }
        if (!petsMenu || System.currentTimeMillis() - lastMenuReadAt < 250) return;
        lastMenuReadAt = System.currentTimeMillis();
        for (var slot : screen.getMenu().slots) {
            if (client.player != null && slot.container == client.player.getInventory()) continue;
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            PetMetadata meta = metadata(stack);
            if (!meta.present()) continue;
            Snapshot candidate = cachePet(stack, meta);
            if (candidate == null) continue;
            var lore = stack.get(DataComponents.LORE);
            List<String> lines = lore == null ? List.of() : lore.lines().stream().map(Component::getString).toList();
            boolean active = Boolean.TRUE.equals(meta.active()) || lines.stream().map(PetMenuParser::plain).anyMatch(line -> line.contains("to despawn!"));
            if (!active) continue;
            if (current != null && System.currentTimeMillis() < awaitTabUntil && !PetMenuParser.samePet(current.name().getString(), candidate.name().getString())) continue;
            current = candidate;
            activePetId = meta.uuid();
            lastReadAt = System.currentTimeMillis();
        }
    }

    private static Snapshot cachePet(ItemStack stack, PetMetadata meta) {
        if (stack.isEmpty() || !meta.present() || meta.type() == null) return null;
        var lore = stack.get(DataComponents.LORE);
        List<String> lines = lore == null ? List.of() : lore.lines().stream().map(Component::getString).toList();
        var details = PetMenuParser.details(lines);
        String heldItem = details.item();
        if (heldItem == null && meta.heldItem() != null) {
            heldItem = SkyBlockItemCatalog.nameForId(meta.heldItem());
            if (heldItem == null) heldItem = meta.heldItem();
        }
        if (heldItem == null) heldItem = Component.translatable("skyblockshortcuts.pet.none").getString();
        Snapshot snapshot = new Snapshot(stack.copy(), stack.getHoverName().copy(), heldItem, details.progress(), details.amount(), false);
        PETS.put(meta.uuid(), meta.type(), snapshot);
        return snapshot;
    }

    private record PetMetadata(Boolean active, String heldItem, String type, String uuid, boolean present) {}
    private static PetMetadata metadata(ItemStack stack) {
        var data = stack.get(DataComponents.CUSTOM_DATA);
        if (data == null) return new PetMetadata(null, null, null, null, false);
        var tag = data.copyTag();
        String json = tag.getString("petInfo").orElse(tag.getCompoundOrEmpty("ExtraAttributes").getString("petInfo").orElse(""));
        if (json.isBlank()) return new PetMetadata(null, null, null, null, false);
        try {
            var object = JsonParser.parseString(json).getAsJsonObject();
            Boolean active = object.has("active") && !object.get("active").isJsonNull() ? object.get("active").getAsBoolean() : null;
            var heldElement = object.has("heldItem") ? object.get("heldItem") : object.get("held_item");
            String held = heldElement != null && !heldElement.isJsonNull() ? heldElement.getAsString() : null;
            var typeElement = object.get("type");
            String type = typeElement != null && !typeElement.isJsonNull() ? typeElement.getAsString() : null;
            var idElement = object.get("uuid");
            String uuid = idElement != null && !idElement.isJsonNull() ? idElement.getAsString()
                    : tag.getString("uuid").orElse(tag.getCompoundOrEmpty("ExtraAttributes").getString("uuid").orElse(null));
            return new PetMetadata(active, held, type, uuid, true);
        } catch (RuntimeException ignored) { return new PetMetadata(null, null, null, null, false); }
    }

    private static void logMenuDiagnostics(AbstractContainerScreen<?> screen, boolean titleMatched) {
        Minecraft client = Minecraft.getInstance();
        int examined = 0, withMetadata = 0, selected = 0, withHeld = 0, parsed = 0, selectedWithHeld = 0, activeWithHeld = 0;
        for (var slot : screen.getMenu().slots) {
            if (client.player != null && slot.container == client.player.getInventory()) continue;
            ItemStack stack = slot.getItem();
            if (stack.isEmpty()) continue;
            examined++;
            PetMetadata meta = metadata(stack);
            if (meta.present()) withMetadata++;
            if (Boolean.TRUE.equals(meta.active())) {
                selected++;
                if (meta.heldItem() != null) activeWithHeld++;
            }
            if (meta.heldItem() != null) withHeld++;
            var lore = stack.get(DataComponents.LORE);
            List<String> lines = lore == null ? List.of() : lore.lines().stream().map(Component::getString).toList();
            var details = PetMenuParser.parse(stack.getHoverName().getString(), lines, meta.active());
            if (details != null) {
                parsed++;
                if (details.item() != null || meta.heldItem() != null) selectedWithHeld++;
            }
        }
        org.slf4j.LoggerFactory.getLogger("Better Inventory").info("Pet HUD diagnostic: titleMatched=" + titleMatched + ", entries=" + examined + ", petMetadata=" + withMetadata + ", activeFlags=" + selected + ", heldIds=" + withHeld + ", activeWithHeld=" + activeWithHeld + ", matchedEntries=" + parsed + ", matchedWithHeld=" + selectedWithHeld + ", tabMatched=" + lastTabMatched);
    }

    private static void readTab(Minecraft client) {
        if (client.getConnection() == null) return;
        Comparator<PlayerInfo> order = Comparator.comparingInt(PlayerInfo::getTabListOrder).reversed()
                .thenComparingInt(p -> p.getGameMode() == GameType.SPECTATOR ? 1 : 0)
                .thenComparing(p -> p.getTeam() == null ? "" : p.getTeam().getName())
                .thenComparing(p -> p.getProfile().name());
        List<Component> components = client.getConnection().getListedOnlinePlayers().stream().sorted(order).limit(80).map(p -> {
            Component name = p.getTabListDisplayName();
            return name != null ? name : PlayerTeam.formatNameForTeam(p.getTeam(), Component.literal(p.getProfile().name()));
        }).toList();
        List<String> lines = components.stream().map(Component::getString).toList();
        for (String line : lines) {
            String clean = PetMenuParser.plain(line).trim();
            if (!clean.startsWith("Profile: ")) continue;
            String profile = clean.substring("Profile: ".length()).trim();
            if (previousProfile != null && !previousProfile.equals(profile)) { PETS.clear(); current = null; pendingId = null; activePetId = null; }
            previousProfile = profile;
            break;
        }
        var pet = PetTabParser.parse(lines);
        if (pet == null) return;
        boolean same = current != null && PetMenuParser.samePet(current.name().getString(), pet.name());
        lastTabMatched = same;
        if (!same && current != null && System.currentTimeMillis() < awaitTabUntil) return;
        String cachedId = PETS.uniqueId(pet.name());
        Snapshot cached = PETS.byId(cachedId, pet.name());
        if (!same) activePetId = cachedId;
        ItemStack icon = same ? current.icon() : cached != null ? cached.icon() : ItemStack.EMPTY;
        if (icon.isEmpty() || (icon.is(Items.PLAYER_HEAD) && !icon.has(DataComponents.PROFILE))) {
            ItemStack portrait = PetIconCatalog.resolve(pet.name());
            icon = portrait.isEmpty() ? new ItemStack(Items.PLAYER_HEAD) : portrait;
        }
        Component tabName = components.stream()
                .filter(c -> PetMenuParser.samePet(c.getString().trim(), pet.name()))
                .findFirst().map(PetNameStyle::trimmed).orElse(null);
        Component name;
        if (PetNameStyle.hasColor(tabName)) name = tabName;
        else if (same && PetNameStyle.hasColor(current.name())) name = current.name();
        else if (cached != null && PetNameStyle.hasColor(cached.name())) name = cached.name();
        else name = Component.literal(pet.name()).withStyle(net.minecraft.ChatFormatting.GRAY);
        String item = pet.item();
        if (item == null || item.equalsIgnoreCase("Unknown")) item = same && current.item() != null ? current.item() : cached != null ? cached.item() : null;
        String progress = pet.progress() != null ? pet.progress() : same ? current.progress() : cached != null ? cached.progress() : null;
        current = new Snapshot(icon, name, item, progress, same && pet.progress() == null ? current.amount() : null, true);
        lastReadAt = System.currentTimeMillis();
    }

    public static double scale() {
        double value = ShortcutConfig.get().petHudScale;
        return Double.isFinite(value) ? Math.max(0.5, Math.min(2.5, value)) : 1.0;
    }
    public static int scaledWidth() { return (int)Math.ceil(WIDTH * scale()); }
    public static int scaledHeight() { return (int)Math.ceil(HEIGHT * scale()); }
    public static int x(int width) { return Math.max(0, Math.min(width - scaledWidth(), (int)(ShortcutConfig.get().petHudX * width))); }
    public static int y(int height) { return Math.max(0, Math.min(height - scaledHeight(), (int)(ShortcutConfig.get().petHudY * height))); }
    public static void move(int x, int y, int width, int height) {
        ShortcutConfig.get().petHudX = Math.max(0, Math.min(Math.max(0, width - scaledWidth()), x)) / (double)Math.max(1, width);
        ShortcutConfig.get().petHudY = Math.max(0, Math.min(Math.max(0, height - scaledHeight()), y)) / (double)Math.max(1, height);
    }
    public static void resize(double step, int mouseX, int mouseY, int width, int height) {
        double oldScale = scale();
        int oldX = x(width), oldY = y(height);
        double next = Math.max(0.5, Math.min(2.5, Math.round((oldScale + step * 0.1) * 10.0) / 10.0));
        ShortcutConfig.get().petHudScale = next;
        double factor = next / oldScale;
        move((int)Math.round(mouseX - (mouseX - oldX) * factor), (int)Math.round(mouseY - (mouseY - oldY) * factor), width, height);
    }
    public static void draw(GuiGraphicsExtractor g, int x, int y, boolean preview) {
        Minecraft mc = Minecraft.getInstance();
        g.pose().pushMatrix();
        g.pose().translate(x, y);
        g.pose().scale((float)scale());
        x = 0; y = 0;
        Snapshot pet = current;
        if (pet != null && System.currentTimeMillis() - lastReadAt > 300_000) { current = null; pet = null; }
        if (preview) { g.fill(x - 2, y - 2, x + WIDTH, y + HEIGHT, 0x88000000); g.outline(x - 2, y - 2, WIDTH + 2, HEIGHT + 2, 0xFFFFFFFF); }
        if (pet == null) {
            g.item(new ItemStack(Items.PLAYER_HEAD), x, y + 2);
            g.text(mc.font, Component.translatable("skyblockshortcuts.pet.no_data"), x + 21, y, 0xFFFFFFFF);
            g.text(mc.font, Component.translatable("skyblockshortcuts.pet.open_menu"), x + 21, y + 10, 0xFFAAAAAA);
            g.pose().popMatrix();
            return;
        }
        g.item(pet.icon(), x, y + 2);
        g.text(mc.font, pet.name(), x + 21, y, 0xFFFFFFFF);
        g.text(mc.font, Component.translatable("skyblockshortcuts.pet.item", pet.item() == null ? Component.translatable("skyblockshortcuts.pet.item_unknown").getString() : pet.item()), x + 21, y + 10, 0xFFAAAAAA);
        g.text(mc.font, pet.progress() == null ? Component.translatable("skyblockshortcuts.pet.unknown") : Component.literal(pet.progress()), x + 21, y + 20, 0xFFAAAAAA);
        if (pet.amount() != null) g.text(mc.font, pet.amount(), x + 21, y + 30, 0xFFAAAAAA);
        g.pose().popMatrix();
    }
}
