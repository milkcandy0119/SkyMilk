package dev.skyblockshortcuts.locks;

import java.util.Map;
import java.util.Objects;
import java.util.Set;

/** State transitions shared by the controls and the slot renderer. */
public final class SlotStates {
    public enum Change { LOCKED, UNLOCKED, BOUND, UNBOUND, EMPTY, INVALID_PAIR, LOCKED_PAIR }

    private static final int[] PAIR_COLORS = {
            0xFF42E879, 0xFF35DDF2, 0xFFFFCF45,
            0xFFC784FF, 0xFFFF914D, 0xFF6D99FF,
            0xFFFF79BA, 0xFFB9EB3D, 0xFFF0F0F0
    };

    private SlotStates() {}

    public static boolean isHotbar(int index) { return index >= 0 && index < 9; }

    public static Change tap(Set<Integer> locked, Map<Integer, Integer> bindings, int index, boolean occupied) {
        if (bindings.containsKey(index)) {
            removePair(bindings, index);
            return Change.UNBOUND;
        }
        if (locked.remove(index)) return Change.UNLOCKED;
        if (!occupied) return Change.EMPTY;
        locked.add(index);
        return Change.LOCKED;
    }

    public static Change bind(Set<Integer> locked, Map<Integer, Integer> bindings, int first, int second) {
        if (first < 0 || second < 0 || first == second || !(isHotbar(first) ^ isHotbar(second))) return Change.INVALID_PAIR;
        if (locked.contains(first) || locked.contains(second)) return Change.LOCKED_PAIR;
        int hotbar = isHotbar(first) ? first : second;
        int other = isHotbar(first) ? second : first;
        if (Objects.equals(bindings.get(other), hotbar)) {
            removePair(bindings, other);
            return Change.UNBOUND;
        }
        removePair(bindings, other);
        bindings.put(other, hotbar);
        refreshHotbar(bindings, hotbar);
        return Change.BOUND;
    }

    public static int pairColor(int index, int partner) {
        int hotbar = isHotbar(index) ? index : partner;
        return isHotbar(hotbar) ? PAIR_COLORS[hotbar] : 0xFFFFFFFF;
    }

    /** Older test versions could save a slot as both locked and linked. Keep the lock. */
    public static void enforceExclusive(Set<Integer> locked, Map<Integer, Integer> bindings) {
        for (int index : locked) removePair(bindings, index);
    }

    private static void removePair(Map<Integer, Integer> bindings, int index) {
        if (isHotbar(index)) {
            bindings.entrySet().removeIf(entry -> !isHotbar(entry.getKey()) && Objects.equals(entry.getValue(), index));
            bindings.remove(index);
        } else {
            Integer hotbar = bindings.remove(index);
            if (hotbar != null && isHotbar(hotbar)) refreshHotbar(bindings, hotbar);
        }
    }

    private static void refreshHotbar(Map<Integer, Integer> bindings, int hotbar) {
        Integer first = bindings.entrySet().stream()
                .filter(entry -> !isHotbar(entry.getKey()) && Objects.equals(entry.getValue(), hotbar))
                .map(Map.Entry::getKey).min(Integer::compareTo).orElse(null);
        if (first == null) bindings.remove(hotbar);
        else bindings.put(hotbar, first);
    }

    public static boolean hasMultiplePartners(Map<Integer, Integer> bindings, int hotbar) {
        return isHotbar(hotbar) && bindings.entrySet().stream()
                .filter(entry -> !isHotbar(entry.getKey()) && Objects.equals(entry.getValue(), hotbar))
                .limit(2).count() > 1;
    }
}
