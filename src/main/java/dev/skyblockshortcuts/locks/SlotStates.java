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
        if (Objects.equals(bindings.get(first), second)) {
            removePair(bindings, first);
            return Change.UNBOUND;
        }
        removePair(bindings, first);
        removePair(bindings, second);
        bindings.put(first, second);
        bindings.put(second, first);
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
        Integer other = bindings.remove(index);
        if (other != null) bindings.remove(other);
    }
}
