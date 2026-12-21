package dev.skyblockshortcuts.config;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import dev.skyblockshortcuts.SkyBlockShortcutsClient;
import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

public final class ShortcutConfig {
    public static final int MAX_SHORTCUTS = 32;
    public static final int MAX_PAGES = 5;
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path PATH = FabricLoader.getInstance().getConfigDir().resolve("skyblock-shortcuts.json");
    private static ShortcutConfig instance = new ShortcutConfig();

    public boolean petHudEnabled = true;
    public boolean shortcutsEnabled = true;
    public boolean showShortcutControls = true;
    public boolean updateNotifications = true;
    public boolean shortcutFreeLayout = false;
    public boolean slotLockEnabled = true;
    public boolean slotSwapEnabled = true;
    public boolean miningHudEnabled = true;
    public boolean miningRingEnabled = true;
    public boolean miningReadyAlert = true;
    public boolean miningReadyFromTimer = false;
    public boolean extraEnabled = false;
    public double extraVolume = 0.5;
    public int extraPreviousSong = -1;
    public double miningHudScale = 1.0;
    public double miningHudX = 0.40;
    public double miningHudY = 0.65;
    public double petHudScale = 1.0;
    public double petHudX = 0.65;
    public double petHudY = 0.80;

    public List<ShortcutEntry> shortcuts = new ArrayList<>();
    public List<List<ShortcutEntry>> additionalShortcutPages = new ArrayList<>();
    public List<Boolean> additionalFreeLayouts = new ArrayList<>();
    private transient int currentPage;
    public enum TooltipMode { BOTH, NAME, COMMAND }
    public TooltipMode tooltipMode = TooltipMode.BOTH;

    public TooltipMode tooltipMode() {
        return tooltipMode == null ? TooltipMode.BOTH : tooltipMode;
    }

    public void cycleTooltipMode() {
        tooltipMode = switch (tooltipMode()) {
            case BOTH -> TooltipMode.NAME;
            case NAME -> TooltipMode.COMMAND;
            case COMMAND -> TooltipMode.BOTH;
        };
    }

    public static ShortcutConfig get() {
        return instance;
    }

    public int page() { return currentPage; }
    public int pageCount() { return 1 + additionalShortcutPages.size(); }
    public boolean isFreeLayout() { return currentPage == 0 ? shortcutFreeLayout : Boolean.TRUE.equals(additionalFreeLayouts.get(currentPage - 1)); }
    public boolean isFreeLayout(int page) { return page == 0 ? shortcutFreeLayout : Boolean.TRUE.equals(additionalFreeLayouts.get(page - 1)); }
    private List<ShortcutEntry> shortcutsAt(int page) {
        return page == 0 ? shortcuts : additionalShortcutPages.get(page - 1);
    }
    private List<ShortcutEntry> currentShortcuts() {
        return shortcutsAt(currentPage);
    }
    public boolean previousPage() {
        if (currentPage == 0) return false;
        currentPage--; return true;
    }
    public boolean nextPage(boolean create) {
        if (currentPage + 1 < pageCount()) { currentPage++; return true; }
        if (!create || pageCount() >= MAX_PAGES) return false;
        additionalShortcutPages.add(new ArrayList<>()); additionalFreeLayouts.add(false); currentPage++; return true;
    }
    /** Drops only pages with no entries, retaining one empty page if necessary. */
    public void removeEmptyPages() {
        List<List<ShortcutEntry>> all = new ArrayList<>();
        all.add(shortcuts); all.addAll(additionalShortcutPages);
        List<Boolean> modes = new ArrayList<>();
        modes.add(shortcutFreeLayout); modes.addAll(additionalFreeLayouts);
        int selected = currentPage;
        List<List<ShortcutEntry>> kept = new ArrayList<>();
        List<Boolean> keptModes = new ArrayList<>();
        int newPage = 0;
        for (int i = 0; i < all.size(); i++) {
            List<ShortcutEntry> page = all.get(i);
            if (page.stream().noneMatch(java.util.Objects::nonNull)) continue;
            if (i <= selected) newPage = kept.size();
            kept.add(page);
            keptModes.add(modes.get(i));
        }
        if (kept.isEmpty()) { kept.add(new ArrayList<>()); keptModes.add(modes.get(selected)); }
        shortcuts = kept.get(0);
        additionalShortcutPages = new ArrayList<>(kept.subList(1, kept.size()));
        shortcutFreeLayout = keptModes.get(0);
        additionalFreeLayouts = new ArrayList<>(keptModes.subList(1, keptModes.size()));
        currentPage = Math.min(newPage, kept.size() - 1);
    }
    public ShortcutEntry at(int slot) {
        List<ShortcutEntry> page = currentShortcuts();
        return slot >= 0 && slot < page.size() ? page.get(slot) : null;
    }

    public void set(int slot, ShortcutEntry entry) {
        List<ShortcutEntry> page = currentShortcuts();
        while (page.size() <= slot) page.add(null);
        page.set(slot, entry);
    }

    public int firstAvailableSlot() {
        for (int i = 0; i < MAX_SHORTCUTS; i++) if (at(i) == null) return i;
        return -1;
    }

    /** Atomically moves an entry to the current page, swapping an occupied fixed slot. */
    public boolean moveFromPage(int sourcePage, int sourceSlot, int targetSlot, int freeX, int freeY) {
        if (sourcePage < 0 || sourcePage >= pageCount()
                || sourceSlot < 0 || sourceSlot >= MAX_SHORTCUTS || targetSlot < 0 || targetSlot >= MAX_SHORTCUTS) return false;
        List<ShortcutEntry> source = shortcutsAt(sourcePage), target = currentShortcuts();
        if (sourceSlot >= source.size() || source.get(sourceSlot) == null) return false;
        ShortcutEntry moving = source.get(sourceSlot);
        ShortcutEntry displaced = targetSlot < target.size() ? target.get(targetSlot) : null;
        boolean sourceFree = isFreeLayout(sourcePage), targetFree = isFreeLayout();
        boolean sameSlot = sourcePage == currentPage && sourceSlot == targetSlot;
        if (targetFree && displaced != null && !sameSlot) return false;
        if (displaced != null && sourceFree) {
            displaced.freeX = moving.freeX != null ? moving.freeX : ShortcutLayout.gridX(sourceSlot);
            displaced.freeY = moving.freeY != null ? moving.freeY : ShortcutLayout.gridY(sourceSlot);
            displaced.freeScale = moving.freeScale != null ? moving.freeScale : 1.0;
        }
        if (targetFree) {
            moving.freeX = freeX; moving.freeY = freeY;
            if (!sourceFree) moving.freeScale = 1.0;
        }
        if (sameSlot) return true;
        while (target.size() <= targetSlot) target.add(null);
        target.set(targetSlot, moving);
        source.set(sourceSlot, displaced);
        return true;
    }

    /** Converts only the layout; no shortcut entries are deleted. */
    public boolean switchShortcutLayout(boolean free) {
        if (isFreeLayout() == free) return true;
        if (free) ShortcutLayout.toFree(currentShortcuts());
        else {
            List<ShortcutEntry> ordered = ShortcutLayout.toFixed(currentShortcuts());
            if (ordered == null) return false;
            if (currentPage == 0) shortcuts = ordered;
            else additionalShortcutPages.set(currentPage - 1, ordered);
        }
        if (currentPage == 0) shortcutFreeLayout = free;
        else additionalFreeLayouts.set(currentPage - 1, free);
        return true;
    }

    public static void load() {
        if (!Files.exists(PATH)) {
            instance.shortcuts.add(new ShortcutEntry("Hub", "minecraft:ender_pearl", "/warp hub"));
            save();
            return;
        }
        try {
            instance = GSON.fromJson(Files.readString(PATH, StandardCharsets.UTF_8), ShortcutConfig.class);
            if (instance == null || instance.shortcuts == null) instance = new ShortcutConfig();
            if (instance.additionalShortcutPages == null) instance.additionalShortcutPages = new ArrayList<>();
            instance.additionalShortcutPages.replaceAll(page -> page == null ? new ArrayList<>() : page);
            if (instance.additionalFreeLayouts == null) instance.additionalFreeLayouts = new ArrayList<>();
            while (instance.additionalFreeLayouts.size() < instance.additionalShortcutPages.size()) instance.additionalFreeLayouts.add(false);
            if (instance.additionalFreeLayouts.size() > instance.additionalShortcutPages.size()) instance.additionalFreeLayouts = new ArrayList<>(instance.additionalFreeLayouts.subList(0, instance.additionalShortcutPages.size()));
        } catch (Exception exception) {
            SkyBlockShortcutsClient.LOGGER.warning("Could not read skyblock-shortcuts.json: " + exception.getMessage());
            instance = new ShortcutConfig();
        }
    }

    public static void save() {
        try {
            Files.createDirectories(PATH.getParent());
            Files.writeString(PATH, GSON.toJson(instance), StandardCharsets.UTF_8);
        } catch (IOException exception) {
            SkyBlockShortcutsClient.LOGGER.warning("Could not save skyblock-shortcuts.json: " + exception.getMessage());
        }
    }
}
