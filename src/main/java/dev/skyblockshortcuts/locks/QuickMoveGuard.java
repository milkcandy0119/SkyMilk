package dev.skyblockshortcuts.locks;

/** Predicts which slots a vanilla moveItemStackTo operation would actually touch. */
public final class QuickMoveGuard {
    public interface Destination {
        int mergeCapacity(int index);
        int emptyCapacity(int index);
        boolean locked(int index);
    }

    private QuickMoveGuard() {}

    public static boolean touchesLocked(int start, int end, boolean reverse, int count,
                                        boolean stackable, Destination destination) {
        int first = reverse ? end - 1 : start;
        int step = reverse ? -1 : 1;
        if (stackable) {
            for (int i = first; i >= start && i < end && count > 0; i += step) {
                int capacity = destination.mergeCapacity(i);
                if (capacity <= 0) continue;
                if (destination.locked(i)) return true;
                count -= Math.min(count, capacity);
            }
        }
        if (count > 0) {
            for (int i = first; i >= start && i < end; i += step) {
                int capacity = destination.emptyCapacity(i);
                if (capacity <= 0) continue;
                if (destination.locked(i)) return true;
                count -= Math.min(count, capacity);
                if (count <= 0) break;
            }
        }
        return false;
    }
}
